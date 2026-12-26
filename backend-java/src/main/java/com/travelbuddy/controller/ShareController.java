package com.travelbuddy.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.security.SecureRandom;
import java.util.List;
import java.util.Map;

/**
 * Stores saved itineraries so a traveler can share them with a short link
 * such as /itinerary?id=ab12cd34.
 */
@RestController
@RequestMapping("/api/share")
public class ShareController {

    private static final String ALPHABET = "abcdefghijkmnpqrstuvwxyz23456789";
    private final SecureRandom random = new SecureRandom();
    private final JdbcTemplate jdbc;

    public ShareController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record ShareRequest(String title, String content) {}

    @PostMapping
    public ResponseEntity<Map<String, Object>> createShare(@RequestBody ShareRequest req) {
        if (req == null || req.content() == null || req.content().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Itinerary content is required"));
        }
        String title = req.title() != null && !req.title().isBlank() ? req.title().trim() : "TravelBuddy itinerary";
        if (title.length() > 140) title = title.substring(0, 140);
        String content = req.content().trim();
        if (content.length() > 20000) content = content.substring(0, 20000);

        String id = newShareId();
        jdbc.update("INSERT INTO shared_itineraries (share_id, title, content) VALUES (?, ?, ?)", id, title, content);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
            "success", true,
            "id", id,
            "path", "/itinerary?id=" + id
        ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getShare(@PathVariable String id) {
        List<Map<String, Object>> rows = jdbc.queryForList(
            "SELECT share_id, title, content, created_at FROM shared_itineraries WHERE share_id = ?", id
        );
        if (rows.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Shared itinerary not found"));
        }
        Map<String, Object> row = rows.get(0);
        return ResponseEntity.ok(Map.of(
            "id", row.get("share_id"),
            "title", row.get("title"),
            "content", row.get("content"),
            "createdAt", String.valueOf(row.get("created_at"))
        ));
    }

    private String newShareId() {
        for (int attempt = 0; attempt < 5; attempt++) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 8; i++) {
                sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
            }
            String id = sb.toString();
            Integer existing = jdbc.queryForObject(
                "SELECT COUNT(*) FROM shared_itineraries WHERE share_id = ?", Integer.class, id
            );
            if (existing == null || existing == 0) return id;
        }
        return Long.toString(System.currentTimeMillis(), 36);
    }
}
