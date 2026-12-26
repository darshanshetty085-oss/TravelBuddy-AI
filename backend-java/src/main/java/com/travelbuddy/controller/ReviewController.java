package com.travelbuddy.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final JdbcTemplate jdbc;

    public ReviewController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record ReviewRequest(
            Integer userId, String authorName, Integer placeId,
            String placeName, String placeType, Integer rating,
            String reviewText, String visitDate) {}

    @GetMapping
    public List<Map<String, Object>> listReviews(@RequestParam(required = false) Integer placeId) {
        if (placeId != null) {
            return jdbc.queryForList(
                "SELECT * FROM reviews WHERE place_id = ? ORDER BY review_id DESC", placeId
            );
        }
        return jdbc.queryForList("SELECT * FROM reviews ORDER BY review_id DESC LIMIT 50");
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> createReview(@RequestBody ReviewRequest req) {
        if (req == null || req.rating() == null || req.rating() < 1 || req.rating() > 5) {
            return ResponseEntity.badRequest().body(Map.of("error", "Rating between 1 and 5 is required"));
        }
        jdbc.update(
            """
            INSERT INTO reviews (user_id, author_name, place_id, place_name, place_type, rating, review_text, visit_date, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'approved')
            """,
            req.userId() != null ? req.userId() : 0,
            req.authorName() != null && !req.authorName().isBlank() ? req.authorName() : "Traveler",
            req.placeId(),
            req.placeName(),
            req.placeType() != null ? req.placeType() : "attraction",
            req.rating(),
            req.reviewText(),
            req.visitDate()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("success", true));
    }

    @PostMapping("/{reviewId}/vote")
    public ResponseEntity<Map<String, Object>> voteHelpful(@PathVariable int reviewId) {
        int updated = jdbc.update(
            "UPDATE reviews SET helpful_count = COALESCE(helpful_count, 0) + 1 WHERE review_id = ?", reviewId
        );
        if (updated == 0) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Review not found"));
        }
        return ResponseEntity.ok(Map.of("success", true));
    }
}
