package com.travelbuddy.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travelbuddy.service.TravelKnowledgeCatalog.DestinationGuide;
import com.travelbuddy.service.TravelKnowledgeCatalog.PracticalTopic;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

/**
 * Pure Java intelligent travel assistant service.
 * Combines intent & sub-aspect detection, conversation topic continuity,
 * structured Indian destination guides, SQLite knowledge/attractions/hotels/tickets search,
 * and optional external LLM fallback.
 */
@Service
public class ChatbotService {

    private static final Logger log = LoggerFactory.getLogger(ChatbotService.class);

    private static final Set<String> STOP_WORDS = Set.of(
        "tell", "me", "about", "what", "is", "are", "the", "a", "an", "in", "of",
        "for", "to", "on", "and", "or", "how", "where", "can", "i", "you", "best",
        "please", "give", "show", "find", "india", "visit", "know", "should", "there",
        "some", "good", "top", "famous", "plan", "trip", "guide", "info", "information"
    );

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;

    @Value("${app.ai.api-url:}")
    private String aiApiUrl;

    @Value("${app.ai.api-key:}")
    private String aiApiKey;

    @Value("${app.ai.model:gpt-4o-mini}")
    private String aiModel;

    public ChatbotService(JdbcTemplate jdbc, ObjectMapper objectMapper) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
    }

    public record PlaceCard(
        String title,
        String subtitle,
        String badge,
        String details,
        Double rating,
        Double price
    ) {}

    public record ChatReply(
        String response,
        String intent,
        double confidence,
        String source,
        String topic,
        List<String> suggestions,
        List<PlaceCard> cards
    ) {}

    public ChatReply reply(String rawMessage, Integer userId, String activeTopic) {
        String message = rawMessage == null ? "" : rawMessage.trim();
        if (message.isEmpty()) {
            return new ChatReply(
                "Please enter a travel question so I can help plan your journey!",
                "help", 1.0, "system", activeTopic,
                List.of("3-day Goa itinerary", "Golden Triangle Tour", "Best beaches in India", "Visa & UPI tips"),
                List.of()
            );
        }

        String lower = message.toLowerCase(Locale.ROOT);
        String intent = detectIntent(lower);

        ChatReply result = switch (intent) {
            case "greeting" -> new ChatReply(
                "Namaste! Welcome to **TravelBuddy AI**.\n\n" +
                "I can help you plan itineraries, compare budgets, discover street food, check visa/UPI/train tips, or find hotels and attraction tickets across India. Where are you thinking of traveling?",
                "greeting", 0.96, "intent", null,
                List.of("Tell me about Goa", "Golden Triangle Tour", "Weekend trips from Bangalore", "Visa & UPI tips"),
                List.of()
            );
            case "farewell" -> new ChatReply(
                "Safe travels and happy exploring! Come back anytime whenever you need itineraries, budget estimates, or local tips.",
                "farewell", 0.96, "intent", activeTopic,
                List.of("Plan a trip to Jaipur", "Best beaches in India", "Emergency numbers in India"),
                List.of()
            );
            case "help" -> new ChatReply(
                "### How I Can Help You\n" +
                "• **City & Region Guides:** Goa, Jaipur, Udaipur, Agra, Delhi, Mumbai, Kerala, Manali, Ladakh, Varanasi, Hampi, Rishikesh, Kashmir, Andaman, Meghalaya & more\n" +
                "• **Smart Follow-Ups:** After picking a place, just ask *\"best time?\"*, *\"budget?\"*, *\"local food?\"*, *\"how to reach?\"*, or *\"itinerary\"*\n" +
                "• **Hotels & Tickets:** Ask *\"Find hotels in Mumbai\"*, *\"budget hotels\"*, or *\"attraction tickets\"*\n" +
                "• **Travel Essentials:** e-Visa, UPI payments, SIM cards, IRCTC trains, safety & emergency helplines",
                "help", 0.96, "intent", activeTopic,
                List.of("Tell me about Kerala Backwaters", "Best food destinations in India", "Find hotels in Mumbai", "SIM card for tourists"),
                List.of()
            );
            default -> resolveTravelQuery(message, lower, intent, activeTopic);
        };

        saveChatHistory(userId, message, result.response());
        return result;
    }

    private ChatReply resolveTravelQuery(String message, String lower, String intent, String activeTopic) {
        String subAspect = detectSubAspect(lower);

        // 1. Hotel or ticket booking intent
        if ("hotel_booking".equals(intent)) {
            ChatReply hotelReply = buildHotelsReply(lower, activeTopic);
            if (hotelReply != null) return hotelReply;
        }
        if ("ticket_booking".equals(intent)) {
            ChatReply ticketReply = buildTicketsReply(lower);
            if (ticketReply != null) return ticketReply;
        }

        // 2. Itinerary requests always return a day-by-day plan, even when a budget is also mentioned
        if ("itinerary".equals(subAspect)) {
            DestinationGuide itineraryDest = findDestinationMatch(lower);
            if (itineraryDest != null) {
                return formatDestinationReply(itineraryDest, "itinerary");
            }
            KnowledgeMatch itineraryMatch = findItineraryKnowledge(lower);
            if (itineraryMatch != null) {
                return new ChatReply(
                    itineraryMatch.answer(),
                    "destination_info",
                    0.94,
                    "knowledge_base",
                    extractTopicHint(lower, activeTopic),
                    List.of("Best time to visit", "Budget breakdown", "Find hotels", "Packing checklist"),
                    List.of()
                );
            }
            if (activeTopic != null && !activeTopic.isBlank()) {
                DestinationGuide topicDest = findDestinationByTopic(activeTopic);
                if (topicDest != null) {
                    return formatDestinationReply(topicDest, "itinerary");
                }
            }
        }

        // 2a. "Yes" / "show me" after the bot offered to show a full itinerary
        ChatReply itineraryFollowUp = resolveItineraryFollowUp(lower, activeTopic);
        if (itineraryFollowUp != null) return itineraryFollowUp;

        // 2b. Check multi-day thematic / curated DB knowledge first when specifically queried
        KnowledgeMatch dbKnowledge = findBestKnowledgeMatch(lower);
        boolean isThematicKnowledgeQuery = lower.contains("golden triangle")
            || lower.contains("kerala highlights")
            || lower.contains("kerala backwater")
            || lower.contains("manali valley")
            || lower.contains("leh-ladakh")
            || lower.contains("leh ladakh")
            || lower.contains("himalayan")
            || lower.contains("temple")
            || lower.contains("wildlife")
            || lower.contains("tiger")
            || lower.contains("heritage")
            || lower.contains("best food")
            || lower.contains("indian dishes")
            || lower.contains("adventure sport")
            || lower.contains("mountains & valleys");

        if (isThematicKnowledgeQuery && dbKnowledge != null && dbKnowledge.score() >= 2.5) {
            return new ChatReply(
                dbKnowledge.answer(),
                "destination_info",
                0.93,
                "knowledge_base",
                extractTopicHint(lower, activeTopic),
                List.of("Best time to visit India", "Budget tips", "Find hotels in Mumbai", "Packing checklist"),
                List.of()
            );
        }

        // 3. Match destination guide (explicitly mentioned OR via conversation context on follow-up)
        DestinationGuide explicitDest = findDestinationMatch(lower);
        if (explicitDest != null) {
            // A hotel or restaurant named in the question (for example "Taj Mahal Palace") wins over the city guide.
            ChatReply exactAttraction = findExactAttractionReply(lower);
            if (exactAttraction != null) return exactAttraction;
            return formatDestinationReply(explicitDest, subAspect);
        }

        // 4. Match practical tourist logistics (visa, UPI, SIM, trains, safety, beaches, hill stations, weekend trips, packing, festivals)
        PracticalTopic practical = findPracticalTopic(lower);
        if (practical != null) {
            return new ChatReply(
                practical.answer(),
                "travel_tips",
                0.91,
                "travel_catalog",
                activeTopic,
                practical.followUps(),
                List.of()
            );
        }

        // 5. Follow-up on activeTopic (e.g. user previously asked about Goa and now asks "what is the budget?" or "food?")
        if (activeTopic != null && !activeTopic.isBlank() && subAspect != null) {
            DestinationGuide contextDest = findDestinationByTopic(activeTopic);
            if (contextDest != null) {
                return formatDestinationReply(contextDest, subAspect);
            }
        }

        // 6. Direct attraction / restaurant / monument lookup from SQLite attractions table
        ChatReply attractionReply = searchAttractions(lower);
        if (attractionReply != null) {
            return attractionReply;
        }

        // 7. General SQLite destination_knowledge fuzzy match
        if (dbKnowledge != null && dbKnowledge.score() >= 2.0) {
            return new ChatReply(
                dbKnowledge.answer(),
                "destination_info",
                Math.min(0.95, 0.55 + dbKnowledge.score() * 0.08),
                "knowledge_base",
                extractTopicHint(lower, activeTopic),
                List.of("Best time to visit India", "Visa & UPI tips", "Find hotels", "Attraction tickets"),
                List.of()
            );
        }

        // 8. Optional external OpenAI-compatible AI fallback if user configured AI_API_KEY
        if (aiApiKey != null && !aiApiKey.isBlank() && aiApiUrl != null && !aiApiUrl.isBlank()) {
            String aiAnswer = callExternalAi(message);
            if (aiAnswer != null && !aiAnswer.isBlank()) {
                return new ChatReply(
                    aiAnswer, intent, 0.85, "external_ai", activeTopic,
                    List.of("Tell me about Goa", "Golden Triangle Tour", "Safety & emergency numbers"),
                    List.of()
                );
            }
        }

        // 9. Helpful tourist guide fallback with clickable prompts
        return new ChatReply(
            "I'm your India travel specialist! I didn't recognize a specific destination or topic in \"" + message + "\", but try asking me about:\n\n" +
            "• **Destinations:** Goa, Jaipur, Udaipur, Taj Mahal (Agra), Delhi, Mumbai, Kerala, Manali, Leh-Ladakh, Varanasi, Hampi, Rishikesh, Kashmir, Andaman, Meghalaya\n" +
            "• **Specific Questions:** *\"Best time to visit Goa\"*, *\"Budget for Leh-Ladakh\"*, *\"Weekend trips from Bangalore\"*, *\"Street food in Delhi\"*\n" +
            "• **Tourist Essentials:** *\"India e-Visa\"*, *\"UPI payments for tourists\"*, *\"SIM card in India\"*, *\"IRCTC train booking\"*, *\"Emergency numbers\"*",
            intent,
            0.45,
            "fallback",
            activeTopic,
            List.of("Tell me about Goa", "Golden Triangle Tour", "India e-Visa & UPI tips", "Best beaches in India"),
            List.of()
        );
    }

    private ChatReply formatDestinationReply(DestinationGuide dest, String subAspect) {
        String text;
        if ("best_time".equals(subAspect)) {
            text = "### Best Time to Visit " + dest.topic() + "\n" + dest.bestTime() +
                "\n\n**Quick Tip:** " + dest.tagline() + ".";
        } else if ("budget".equals(subAspect)) {
            text = "### " + dest.topic() + " Budget Estimate\n**Budget:** " + budgetValue(dest.budgetRange()) +
                "\n\n**Season Note:** " + dest.bestTime();
        } else if ("how_to_reach".equals(subAspect)) {
            text = "### How to Reach " + dest.topic() + "\n" + dest.howToReach();
        } else if ("food".equals(subAspect)) {
            text = "### Must-Try Food in " + dest.topic() + "\n" + dest.localFood();
        } else if ("itinerary".equals(subAspect)) {
            text = "### " + dest.topic() + " \u2014 Day-by-Day Itinerary\n" + dest.itinerary() +
                "\n\n**Estimated Budget:** " + budgetValue(dest.budgetRange());
        } else if ("places".equals(subAspect)) {
            text = "### Top Places to Visit in " + dest.topic() + "\n" + dest.topPlaces();
        } else {
            text = "### " + dest.topic() + " — " + dest.tagline() + "\n\n" +
                dest.overview() + "\n\n" +
                "**Top Places:**\n" + dest.topPlaces() + "\n\n" +
                "**Best Time:** " + dest.bestTime() + "\n" +
                "**Budget:** " + budgetValue(dest.budgetRange()) + "\n" +
                "**Must-Try Food:** " + dest.localFood() + "\n\n" +
                dest.itinerary();
        }

        List<PlaceCard> cards = findCardsForTopic(dest.topic());
        return new ChatReply(
            text,
            "destination_info",
            0.94,
            "travel_catalog",
            dest.topic(),
            dest.followUps(),
            cards
        );
    }

    private List<PlaceCard> findCardsForTopic(String topic) {
        String like = "%" + topic.toLowerCase(Locale.ROOT) + "%";
        List<Map<String, Object>> rows = jdbc.queryForList(
            "SELECT name, location, category, timings, entry_fee, rating FROM attractions " +
            "WHERE LOWER(name) LIKE ? OR LOWER(location) LIKE ? OR LOWER(description) LIKE ? ORDER BY rating DESC LIMIT 3",
            like, like, like
        );
        List<PlaceCard> cards = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            double fee = r.get("entry_fee") instanceof Number n ? n.doubleValue() : 0.0;
            Double rating = r.get("rating") instanceof Number n ? n.doubleValue() : null;
            String category = str(r.get("category"));
            cards.add(new PlaceCard(
                str(r.get("name")),
                str(r.get("location")),
                category,
                cardDetails(category, str(r.get("timings")), fee),
                rating,
                fee
            ));
        }
        return cards;
    }

    private ChatReply buildHotelsReply(String lowerQuery, String activeTopic) {
        boolean budgetFilter = lowerQuery.contains("budget") || lowerQuery.contains("cheap") || lowerQuery.contains("affordable");
        String cityFilter = detectCity(lowerQuery);
        if (cityFilter == null && activeTopic != null && !activeTopic.isBlank()) {
            cityFilter = detectCity(activeTopic.toLowerCase(Locale.ROOT));
        }
        String order = budgetFilter ? "price_per_night ASC" : "rating DESC";
        List<Map<String, Object>> hotels = cityFilter != null
            ? jdbc.queryForList(
                "SELECT name, location, city, price_per_night, rating, amenities FROM hotels WHERE available_rooms > 0 AND LOWER(city) = ? ORDER BY " + order + " LIMIT 5",
                cityFilter)
            : jdbc.queryForList(
                "SELECT name, location, city, price_per_night, rating, amenities FROM hotels WHERE available_rooms > 0 ORDER BY " + order + " LIMIT 5"
            );
        if (hotels.isEmpty()) return null;

        String cityLabel = cityFilter != null ? capitalize(cityFilter) : null;
        StringBuilder sb = new StringBuilder((budgetFilter
            ? "### Best Budget-Friendly Hotels"
            : "### Top Recommended Hotels") + (cityLabel != null ? " in " + cityLabel : "") + "\n\n");
        List<PlaceCard> cards = new ArrayList<>();
        for (Map<String, Object> h : hotels) {
            double price = h.get("price_per_night") instanceof Number n ? n.doubleValue() : 0.0;
            double rating = h.get("rating") instanceof Number n ? n.doubleValue() : 4.2;
            String name = str(h.get("name"));
            String loc = joinLocation(str(h.get("location")), str(h.get("city")));
            sb.append(String.format(
                "• **%s** (%s) — ₹%,.0f/night | %.1f ⭐\n  Amenities: %s\n",
                name, loc, price, rating, str(h.get("amenities"))
            ));
            cards.add(new PlaceCard(name, loc, "hotel", str(h.get("amenities")), rating, price));
        }
        sb.append("\nTip: You can reserve any hotel directly from the **Explore & Book** tab on the right!");
        return new ChatReply(
            sb.toString().trim(),
            "hotel_booking",
            0.91,
            "hotels_db",
            cityLabel != null ? cityLabel : activeTopic,
            List.of("Show budget hotels", "Show attraction tickets", "Tell me about Mumbai", "Currency & UPI tips"),
            cards
        );
    }

    private ChatReply buildTicketsReply(String lowerQuery) {
        String cityFilter = detectCity(lowerQuery);
        List<Map<String, Object>> tickets = cityFilter != null
            ? jdbc.queryForList(
                "SELECT attraction_name, location, city, ticket_price, opening_time, closing_time, category FROM attraction_tickets WHERE available_slots > 0 AND LOWER(city) = ? ORDER BY ticket_price ASC LIMIT 5",
                cityFilter)
            : jdbc.queryForList(
                "SELECT attraction_name, location, city, ticket_price, opening_time, closing_time, category FROM attraction_tickets WHERE available_slots > 0 ORDER BY ticket_price ASC LIMIT 5"
            );
        if (tickets.isEmpty()) return null;

        StringBuilder sb = new StringBuilder("### Popular Attraction Tickets" + (cityFilter != null ? " in " + capitalize(cityFilter) : "") + "\n\n");
        List<PlaceCard> cards = new ArrayList<>();
        for (Map<String, Object> t : tickets) {
            double price = t.get("ticket_price") instanceof Number n ? n.doubleValue() : 0.0;
            String name = str(t.get("attraction_name"));
            String loc = joinLocation(str(t.get("location")), str(t.get("city")));
            String hours = str(t.get("opening_time")) + " – " + str(t.get("closing_time"));
            sb.append(String.format("• **%s** (%s) — ₹%,.0f/person (%s)\n", name, loc, price, hours));
            cards.add(new PlaceCard(name, loc, str(t.get("category")), "Hours: " + hours, null, price));
        }
        sb.append("\nTip: Open the **Explore & Book** panel to reserve tickets instantly.");
        return new ChatReply(
            sb.toString().trim(),
            "ticket_booking",
            0.90,
            "tickets_db",
            null,
            List.of("Find hotels in Mumbai", "Tell me about Mumbai", "Open AR Navigator tips"),
            cards
        );
    }

    private DestinationGuide findDestinationMatch(String lowerQuery) {
        List<String> queryTokens = tokenize(lowerQuery);
        DestinationGuide best = null;
        double bestScore = 0.0;

        for (DestinationGuide dest : TravelKnowledgeCatalog.DESTINATIONS) {
            double score = 0.0;
            for (String alias : dest.aliases()) {
                if (lowerQuery.equals(alias)) {
                    score += 10.0;
                } else if (lowerQuery.contains(alias)) {
                    score += alias.length() >= 5 ? 6.0 : 4.5;
                }
                for (String qt : queryTokens) {
                    if (qt.equals(alias)) {
                        score += 4.0;
                    } else if (qt.length() >= 4 && alias.length() >= 4 && !alias.contains(" ") && levenshteinDistance(qt, alias) <= 1) {
                        score += 2.5;
                    }
                }
            }
            if (score > bestScore) {
                bestScore = score;
                best = dest;
            }
        }
        return bestScore >= 2.5 ? best : null;
    }

    private DestinationGuide findDestinationByTopic(String topic) {
        for (DestinationGuide dest : TravelKnowledgeCatalog.DESTINATIONS) {
            if (dest.topic().equalsIgnoreCase(topic)) return dest;
        }
        return null;
    }

    private PracticalTopic findPracticalTopic(String lowerQuery) {
        List<String> tokens = tokenize(lowerQuery);
        PracticalTopic best = null;
        double bestScore = 0.0;

        for (PracticalTopic topic : TravelKnowledgeCatalog.PRACTICAL_TOPICS) {
            double score = 0.0;
            for (String kw : topic.keywords()) {
                if (lowerQuery.contains(kw)) {
                    score += kw.contains(" ") ? 5.0 : 3.0;
                }
                for (String t : tokens) {
                    if (t.equals(kw)) {
                        score += 2.0;
                    } else if (t.length() >= 4 && kw.length() >= 4 && !kw.contains(" ") && levenshteinDistance(t, kw) <= 1) {
                        score += 1.2;
                    }
                }
            }
            if (score > bestScore) {
                bestScore = score;
                best = topic;
            }
        }
        return bestScore >= 3.0 ? best : null;
    }

    private record KnowledgeMatch(String answer, double score) {}

    private KnowledgeMatch findBestKnowledgeMatch(String lowerQuery) {
        List<Map<String, Object>> rows = jdbc.queryForList(
            "SELECT category, keywords, question, answer FROM destination_knowledge"
        );
        if (rows.isEmpty()) return null;

        List<String> queryTokens = tokenize(lowerQuery);
        String bestAnswer = null;
        double bestScore = 0.0;

        for (Map<String, Object> row : rows) {
            String question = str(row.get("question")).toLowerCase(Locale.ROOT);
            String keywords = str(row.get("keywords")).toLowerCase(Locale.ROOT);
            String category = str(row.get("category")).toLowerCase(Locale.ROOT);
            String answer = str(row.get("answer"));

            double score = 0.0;
            if (question.equals(lowerQuery)) {
                score += 10.0;
            } else if (question.contains(lowerQuery) || lowerQuery.contains(question)) {
                score += 6.0;
            }

            for (String phrase : keywords.split(",")) {
                String trimmed = phrase.trim();
                if (trimmed.length() >= 3 && lowerQuery.contains(trimmed)) {
                    score += 3.5;
                }
            }

            Set<String> targetTokens = new HashSet<>(tokenize(question + " " + keywords + " " + category));
            for (String qt : queryTokens) {
                if (targetTokens.contains(qt)) {
                    score += 1.5;
                } else {
                    for (String tt : targetTokens) {
                        if (qt.length() >= 4 && tt.length() >= 4 && levenshteinDistance(qt, tt) <= 1) {
                            score += 1.0;
                            break;
                        }
                    }
                }
            }

            if (score > bestScore) {
                bestScore = score;
                bestAnswer = answer;
            }
        }
        return bestAnswer != null ? new KnowledgeMatch(bestAnswer, bestScore) : null;
    }

    private ChatReply searchAttractions(String lowerQuery) {
        List<String> tokens = tokenize(lowerQuery);
        List<Map<String, Object>> rows = jdbc.queryForList(
            "SELECT name, location, description, category, timings, entry_fee, rating FROM attractions"
        );
        Map<String, Object> best = null;
        double bestScore = 0.0;

        for (Map<String, Object> row : rows) {
            String name = str(row.get("name")).toLowerCase(Locale.ROOT);
            String location = str(row.get("location")).toLowerCase(Locale.ROOT);
            String category = str(row.get("category")).toLowerCase(Locale.ROOT);

            double score = 0.0;
            if (lowerQuery.contains(name)) score += 6.0;
            for (String token : tokens) {
                if (name.contains(token)) score += 2.2;
                if (location.contains(token)) score += 1.0;
                if (category.contains(token)) score += 0.8;
            }
            if (score > bestScore) {
                bestScore = score;
                best = row;
            }
        }

        if (best == null || bestScore < 2.2) return null;
        return attractionReply(best);
    }

    /** Matches a hotel or restaurant only when its full name is in the question (for example "Taj Mahal Palace"). */
    private ChatReply findExactAttractionReply(String lowerQuery) {
        List<Map<String, Object>> rows = jdbc.queryForList(
            "SELECT name, location, description, category, timings, entry_fee, rating FROM attractions WHERE LOWER(category) IN ('hotel', 'restaurant')"
        );
        Map<String, Object> best = null;
        int bestLength = 0;
        for (Map<String, Object> row : rows) {
            String name = str(row.get("name")).toLowerCase(Locale.ROOT);
            if (name.length() >= 4 && lowerQuery.contains(name) && name.length() > bestLength) {
                best = row;
                bestLength = name.length();
            }
        }
        return best == null ? null : attractionReply(best);
    }

    private ChatReply attractionReply(Map<String, Object> row) {
        String name = str(row.get("name"));
        String location = str(row.get("location"));
        String category = str(row.get("category"));
        String timings = str(row.get("timings"));
        double fee = row.get("entry_fee") instanceof Number n ? n.doubleValue() : 0.0;
        Double rating = row.get("rating") instanceof Number n ? n.doubleValue() : null;
        String feeText = category.equalsIgnoreCase("hotel") || category.equalsIgnoreCase("restaurant")
            ? "Not applicable"
            : (fee <= 0 ? "Free" : "₹" + String.format(Locale.US, "%.0f", fee));

        String response = String.format(
            "### %s\n• **Location:** %s\n• **Category:** %s\n• **Timings:** %s\n• **Entry Fee:** %s\n• **Rating:** %s ⭐\n\n%s",
            name, location, category, timings, feeText, rating != null ? rating : "4.5", str(row.get("description"))
        );
        PlaceCard card = new PlaceCard(name, location, category, cardDetails(category, timings, fee), rating, fee);
        return new ChatReply(
            response,
            "destination_info",
            0.88,
            "attractions_db",
            name,
            List.of("Find hotels nearby", "Ticket prices", "Best time to visit India"),
            List.of(card)
        );
    }

    private String callExternalAi(String userMessage) {
        try {
            Map<String, Object> payload = Map.of(
                "model", aiModel,
                "messages", List.of(
                    Map.of("role", "system", "content", "You are a helpful and expert Indian travel guide. Provide concise itineraries, budget tips, and cultural insights."),
                    Map.of("role", "user", "content", userMessage)
                )
            );
            String json = objectMapper.writeValueAsString(payload);
            HttpClient httpClient = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(5))
                    .build();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(aiApiUrl))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + aiApiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            HttpResponse<String> resp = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                JsonNode root = objectMapper.readTree(resp.body());
                return root.path("choices").path(0).path("message").path("content").asText(null);
            }
        } catch (Exception e) {
            log.warn("External AI fallback failed: {}", e.getMessage());
        }
        return null;
    }

    private void saveChatHistory(Integer userId, String userMsg, String botResp) {
        try {
            jdbc.update(
                "INSERT INTO chat_history (user_id, user_message, bot_response) VALUES (?, ?, ?)",
                userId, userMsg, botResp
            );
        } catch (Exception e) {
            log.debug("Could not persist chat history: {}", e.getMessage());
        }
    }

    private String detectIntent(String lower) {
        if (lower.matches("^(hi|hello|hey|namaste|hola|good morning|good afternoon|good evening)\\b[!.]*")) {
            return "greeting";
        }
        if (lower.matches(".*\\b(bye|goodbye|see you|take care|good night)\\b.*")) {
            return "farewell";
        }
        if (lower.matches("^(help|what can you do|features)\\b.*")) {
            return "help";
        }
        if (lower.contains("hotel") || lower.contains("stay") || lower.contains("resort") || lower.contains("accommodation")) {
            return "hotel_booking";
        }
        if (lower.contains("ticket") || lower.contains("entry fee") || lower.contains("book pass")) {
            return "ticket_booking";
        }
        return "destination_info";
    }

    private String detectSubAspect(String lower) {
        // Itinerary is checked first so "3-day Goa itinerary with budget" returns a day-by-day plan, not only costs.
        if (matchesItineraryRequest(lower)) {
            return "itinerary";
        }
        if (lower.contains("best time") || lower.contains("when to") || lower.contains("season") || lower.contains("weather") || lower.contains("climate") || lower.contains("snowfall")) {
            return "best_time";
        }
        if (lower.contains("budget") || lower.contains("cost") || lower.contains("how much") || lower.contains("expense") || lower.contains("cheap")) {
            return "budget";
        }
        if (lower.contains("how to reach") || lower.contains("get to") || lower.contains("nearest airport") || lower.contains("nearest railway")) {
            return "how_to_reach";
        }
        if (lower.contains("food") || lower.contains("eat") || lower.contains("dish") || lower.contains("cuisine") || lower.contains("street food")) {
            return "food";
        }
        if (lower.contains("places to visit") || lower.contains("things to do") || lower.contains("attractions") || lower.contains("sightseeing")) {
            return "places";
        }
        return null;
    }

    private static boolean matchesItineraryRequest(String lower) {
        return lower.contains("itinerary")
            || lower.contains("day-by-day")
            || lower.contains("day by day")
            || lower.contains("day-wise")
            || lower.contains("daywise")
            || lower.contains("day plan")
            || lower.contains("daily plan")
            || lower.contains("trip plan")
            || lower.contains("travel plan")
            || lower.contains("schedule")
            || lower.matches(".*\\b\\d+\\s*[- ]?day(s)?\\b.*");
    }

    private KnowledgeMatch findItineraryKnowledge(String lowerQuery) {
        List<Map<String, Object>> rows = jdbc.queryForList(
            "SELECT keywords, question, answer FROM destination_knowledge"
        );
        List<String> queryTokens = tokenize(lowerQuery);
        Set<String> generic = Set.of("itinerary", "day", "days", "plan", "trip", "travel", "tour", "india",
            "guide", "show", "give", "make", "need", "want", "please", "full", "detailed", "detail",
            "budget", "cost", "price", "cheap", "affordable", "total", "under", "within", "less",
            "around", "approx", "rs", "inr", "rupees", "for", "with", "and");
        String bestAnswer = null;
        double bestScore = 0.0;
        for (Map<String, Object> row : rows) {
            String answer = str(row.get("answer"));
            if (!answer.contains("Day 1")) continue;
            String question = str(row.get("question")).toLowerCase(Locale.ROOT);
            String keywords = str(row.get("keywords")).toLowerCase(Locale.ROOT);
            String haystack = question + " " + keywords;
            double score = 0.0;
            for (String phrase : keywords.split(",")) {
                String trimmed = phrase.trim();
                if (trimmed.length() < 3 || genericPhrase(trimmed, generic)) continue;
                if (lowerQuery.contains(trimmed)) {
                    score += 4.0;
                }
            }
            for (String token : queryTokens) {
                if (generic.contains(token)) continue;
                if (haystack.contains(token)) score += 1.5;
            }
            if (score > bestScore) {
                bestScore = score;
                bestAnswer = answer;
            }
        }
        return bestAnswer != null && bestScore >= 1.5 ? new KnowledgeMatch(bestAnswer, bestScore) : null;
    }

    private static boolean genericPhrase(String phrase, Set<String> generic) {
        for (String word : phrase.split("\\s+")) {
            if (word.isEmpty()) continue;
            if (word.matches("\\d+.*") || generic.contains(word)) continue;
            return false;
        }
        return true;
    }

    private ChatReply resolveItineraryFollowUp(String lower, String activeTopic) {
        if (activeTopic == null || activeTopic.isBlank()) return null;
        if (!lower.matches("^(yes|yeah|yep|sure|ok|okay|please|show|show me|show it|show me the itinerary|full itinerary|yes please)[!. ]*$")) {
            return null;
        }
        String topic = activeTopic.toLowerCase(Locale.ROOT);
        KnowledgeMatch itinerary = null;
        DestinationGuide dest = null;
        if (topic.contains("kerala") || topic.contains("backwater")) {
            itinerary = findItineraryKnowledge("kerala highlights");
        } else if (topic.contains("taj mahal") || topic.contains("golden")) {
            itinerary = findItineraryKnowledge("golden triangle");
        } else if (topic.contains("manali") || topic.contains("leh") || topic.contains("ladakh")) {
            itinerary = findItineraryKnowledge("himalayan adventure");
        } else {
            dest = findDestinationByTopic(activeTopic);
        }
        if (itinerary != null) {
            return new ChatReply(
                itinerary.answer(),
                "destination_info",
                0.94,
                "knowledge_base",
                activeTopic,
                List.of("Best time to visit", "Budget breakdown", "Find hotels", "Packing checklist"),
                List.of()
            );
        }
        if (dest != null) {
            return formatDestinationReply(dest, "itinerary");
        }
        return null;
    }

    private String detectCity(String lowerQuery) {
        if (lowerQuery == null || lowerQuery.isBlank()) return null;
        List<String> cities = jdbc.queryForList("SELECT DISTINCT city FROM hotels", String.class);
        String best = null;
        for (String city : cities) {
            if (city == null || city.isBlank()) continue;
            String candidate = city.trim().toLowerCase(Locale.ROOT);
            if (lowerQuery.matches(".*\\b" + java.util.regex.Pattern.quote(candidate) + "\\b.*")
                && (best == null || candidate.length() > best.length())) {
                best = candidate;
            }
        }
        return best;
    }

    private static String cardDetails(String category, String timings, double fee) {
        StringBuilder details = new StringBuilder("Timings: ").append(timings);
        if (category.equalsIgnoreCase("hotel")) {
            details.append(" \u2022 Room rates in Explore & Book");
        } else if (category.equalsIgnoreCase("restaurant") || category.equalsIgnoreCase("itinerary")) {
            details.append(" \u2022 No ticket needed");
        } else if (fee > 0) {
            details.append(" \u2022 Entry: \u20b9").append(Math.round(fee));
        } else {
            details.append(" \u2022 Free entry");
        }
        return details.toString();
    }

    private static String joinLocation(String location, String city) {
        String loc = location == null ? "" : location.trim();
        String name = city == null ? "" : city.trim();
        if (loc.isEmpty()) return name;
        if (name.isEmpty() || loc.toLowerCase(Locale.ROOT).contains(name.toLowerCase(Locale.ROOT))) return loc;
        return loc + ", " + name;
    }

    private static String capitalize(String value) {
        if (value == null || value.isEmpty()) return "";
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    private static String budgetValue(String budgetRange) {
        String value = budgetRange == null ? "" : budgetRange.strip();
        if (value.startsWith("**Budget:**")) {
            value = value.substring("**Budget:**".length()).strip();
        }
        return value;
    }

    private static String extractTopicHint(String lower, String activeTopic) {
        if (lower.contains("golden triangle")) return "Jaipur";
        if (lower.contains("kerala")) return "Kerala";
        if (lower.contains("ladakh") || lower.contains("manali")) return "Manali";
        return activeTopic;
    }

    private static List<String> tokenize(String text) {
        String[] raw = text.replaceAll("[^a-z0-9\\s]", " ").split("\\s+");
        List<String> tokens = new ArrayList<>();
        for (String w : raw) {
            if (w.length() >= 3 && !STOP_WORDS.contains(w)) {
                tokens.add(w);
            }
        }
        return tokens;
    }

    private static int levenshteinDistance(String a, String b) {
        int[] dp = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) dp[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            int prev = dp[0];
            dp[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int temp = dp[j];
                if (a.charAt(i - 1) == b.charAt(j - 1)) {
                    dp[j] = prev;
                } else {
                    dp[j] = 1 + Math.min(prev, Math.min(dp[j - 1], dp[j]));
                }
                prev = temp;
            }
        }
        return dp[b.length()];
    }

    private static String str(Object val) {
        return val == null ? "" : String.valueOf(val);
    }
}
