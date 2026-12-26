package com.travelbuddy.service;

import com.travelbuddy.service.TravelKnowledgeCatalog.DestinationGuide;
import com.travelbuddy.service.TravelKnowledgeCatalog.PracticalTopic;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * In-memory TF-IDF Cosine-Similarity RAG (Retrieval-Augmented Generation) engine.
 * Indexes TravelKnowledgeCatalog plus relational rows from destination_knowledge,
 * attractions, hotels, and attraction_tickets so natural-language queries retrieve
 * semantically relevant grounded documents with zero external API requirement.
 */
@Service
public class TravelRagService {

    private static final Logger log = LoggerFactory.getLogger(TravelRagService.class);

    private static final Set<String> STOP_WORDS = Set.of(
        "the", "and", "for", "with", "that", "this", "from", "are", "was", "were",
        "can", "you", "your", "about", "what", "when", "where", "how", "who", "tell",
        "best", "give", "show", "find", "plan", "trip", "please", "some", "have"
    );

    public record DocumentChunk(
        String id,
        String source,
        String title,
        String content,
        Map<String, String> metadata
    ) {}

    public record RetrievedChunk(
        DocumentChunk document,
        double score
    ) {}

    private final JdbcTemplate jdbc;
    private final List<DocumentChunk> chunks = new ArrayList<>();
    private final List<Map<String, Double>> tfIdfVectors = new ArrayList<>();
    private final Map<String, Double> idf = new HashMap<>();

    public TravelRagService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @PostConstruct
    public synchronized void reindex() {
        chunks.clear();
        tfIdfVectors.clear();
        idf.clear();

        // 1. Index structured destination guides
        for (DestinationGuide d : TravelKnowledgeCatalog.DESTINATIONS) {
            String text = d.topic() + " " + String.join(" ", d.aliases()) + " " +
                d.tagline() + " " + d.overview() + " " + d.topPlaces() + " " +
                d.bestTime() + " " + d.budgetRange() + " " + d.localFood() + " " + d.itinerary();
            chunks.add(new DocumentChunk(
                "dest-" + d.topic().toLowerCase(Locale.ROOT),
                "travel_catalog",
                d.topic() + " — " + d.tagline(),
                text,
                Map.of("type", "destination", "topic", d.topic())
            ));
        }

        // 2. Index practical tourist topics
        for (PracticalTopic t : TravelKnowledgeCatalog.PRACTICAL_TOPICS) {
            chunks.add(new DocumentChunk(
                "topic-" + t.id(),
                "travel_catalog",
                t.title(),
                t.title() + " " + String.join(" ", t.keywords()) + " " + t.answer(),
                Map.of("type", "travel_tips", "topic", t.id())
            ));
        }

        // 3. Index DB destination_knowledge
        try {
            List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT knowledge_id, category, keywords, question, answer FROM destination_knowledge"
            );
            for (Map<String, Object> r : rows) {
                chunks.add(new DocumentChunk(
                    "kb-" + r.get("knowledge_id"),
                    "destination_knowledge",
                    str(r.get("question")),
                    str(r.get("question")) + " " + str(r.get("keywords")) + " " + str(r.get("category")) + " " + str(r.get("answer")),
                    Map.of("type", "faq", "category", str(r.get("category")))
                ));
            }
        } catch (Exception e) {
            log.debug("Skipped destination_knowledge indexing: {}", e.getMessage());
        }

        // 4. Index DB attractions
        try {
            List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT attr_id, name, location, description, category, timings, entry_fee, rating FROM attractions"
            );
            for (Map<String, Object> r : rows) {
                String content = str(r.get("name")) + " in " + str(r.get("location")) +
                    " (" + str(r.get("category")) + "). " + str(r.get("description")) +
                    " Timings: " + str(r.get("timings")) + ", Entry fee: ₹" + str(r.get("entry_fee")) +
                    ", Rating: " + str(r.get("rating"));
                chunks.add(new DocumentChunk(
                    "attr-" + r.get("attr_id"),
                    "attractions",
                    str(r.get("name")),
                    content,
                    Map.of("type", "attraction", "location", str(r.get("location")), "category", str(r.get("category")))
                ));
            }
        } catch (Exception e) {
            log.debug("Skipped attractions indexing: {}", e.getMessage());
        }

        buildTfIdfIndex();
        log.info("TravelRagService indexed {} document chunks ({} unique terms)", chunks.size(), idf.size());
    }

    public synchronized List<RetrievedChunk> retrieve(String query, int topK) {
        if (query == null || query.isBlank() || chunks.isEmpty()) {
            return List.of();
        }
        Map<String, Double> queryVec = toTfIdf(tokenize(query));
        if (queryVec.isEmpty()) {
            return List.of();
        }

        List<RetrievedChunk> scored = new ArrayList<>();
        for (int i = 0; i < chunks.size(); i++) {
            double sim = cosineSimilarity(queryVec, tfIdfVectors.get(i));
            if (sim > 0.05) {
                scored.add(new RetrievedChunk(chunks.get(i), Math.round(sim * 1000.0) / 1000.0));
            }
        }
        scored.sort((a, b) -> Double.compare(b.score(), a.score()));
        return scored.subList(0, Math.min(Math.max(1, topK), scored.size()));
    }

    public synchronized Map<String, Object> indexStats() {
        Map<String, Long> bySource = new LinkedHashMap<>();
        for (DocumentChunk c : chunks) {
            bySource.merge(c.source(), 1L, Long::sum);
        }
        return Map.of(
            "totalChunks", chunks.size(),
            "vocabularySize", idf.size(),
            "algorithm", "TF-IDF Cosine Similarity (RAG)",
            "sources", bySource
        );
    }

    private void buildTfIdfIndex() {
        List<List<String>> tokenizedDocs = new ArrayList<>(chunks.size());
        Map<String, Integer> docFreq = new HashMap<>();

        for (DocumentChunk chunk : chunks) {
            List<String> tokens = tokenize(chunk.title() + " " + chunk.content());
            tokenizedDocs.add(tokens);
            Set<String> unique = new HashSet<>(tokens);
            for (String term : unique) {
                docFreq.merge(term, 1, Integer::sum);
            }
        }

        int n = Math.max(1, chunks.size());
        for (Map.Entry<String, Integer> entry : docFreq.entrySet()) {
            idf.put(entry.getKey(), Math.log((n + 1.0) / (entry.getValue() + 1.0)) + 1.0);
        }

        for (List<String> tokens : tokenizedDocs) {
            tfIdfVectors.add(toTfIdf(tokens));
        }
    }

    private Map<String, Double> toTfIdf(List<String> tokens) {
        Map<String, Integer> counts = new HashMap<>();
        for (String t : tokens) {
            if (idf.containsKey(t)) {
                counts.merge(t, 1, Integer::sum);
            }
        }
        Map<String, Double> vec = new HashMap<>();
        int total = Math.max(1, tokens.size());
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            double tf = (double) e.getValue() / total;
            vec.put(e.getKey(), tf * idf.getOrDefault(e.getKey(), 0.0));
        }
        return vec;
    }

    private static double cosineSimilarity(Map<String, Double> a, Map<String, Double> b) {
        double dot = 0.0, normA = 0.0, normB = 0.0;
        for (double v : a.values()) normA += v * v;
        for (double v : b.values()) normB += v * v;
        if (normA == 0.0 || normB == 0.0) return 0.0;

        for (Map.Entry<String, Double> e : a.entrySet()) {
            Double bv = b.get(e.getKey());
            if (bv != null) {
                dot += e.getValue() * bv;
            }
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    private static List<String> tokenize(String text) {
        if (text == null) return List.of();
        String[] raw = text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9\\s]", " ").split("\\s+");
        List<String> out = new ArrayList<>();
        for (String w : raw) {
            if (w.length() >= 3 && !STOP_WORDS.contains(w)) {
                out.add(w);
            }
        }
        return out;
    }

    private static String str(Object val) {
        return val == null ? "" : String.valueOf(val);
    }
}
