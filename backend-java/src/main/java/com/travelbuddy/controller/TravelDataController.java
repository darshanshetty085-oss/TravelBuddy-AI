package com.travelbuddy.controller;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class TravelDataController {

    private final JdbcTemplate jdbc;

    public TravelDataController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
            "status", "ok",
            "runtime", "Java " + System.getProperty("java.version"),
            "framework", "Spring Boot"
        );
    }

    @Cacheable(value = "attractions", key = "(#category ?: '') + ':' + (#q ?: '')")
    @GetMapping({"/attractions", "/places"})
    public List<Map<String, Object>> attractions(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String q) {
        if (category != null && !category.isBlank()) {
            return jdbc.queryForList(
                "SELECT * FROM attractions WHERE LOWER(category) = LOWER(?) ORDER BY rating DESC",
                category.trim()
            );
        }
        if (q != null && !q.isBlank()) {
            String like = "%" + q.trim().toLowerCase() + "%";
            return jdbc.queryForList(
                "SELECT * FROM attractions WHERE LOWER(name) LIKE ? OR LOWER(location) LIKE ? OR LOWER(description) LIKE ? ORDER BY rating DESC",
                like, like, like
            );
        }
        return jdbc.queryForList("SELECT * FROM attractions ORDER BY rating DESC");
    }

    @Cacheable(value = "hotels", key = "#city ?: ''")
    @GetMapping("/hotels")
    public List<Map<String, Object>> hotels(@RequestParam(required = false) String city) {
        if (city != null && !city.isBlank()) {
            return jdbc.queryForList(
                "SELECT * FROM hotels WHERE LOWER(city) LIKE LOWER(?) ORDER BY rating DESC",
                "%" + city.trim() + "%"
            );
        }
        return jdbc.queryForList("SELECT * FROM hotels ORDER BY rating DESC");
    }

    @Cacheable(value = "tickets", key = "#city ?: ''")
    @GetMapping("/tickets")
    public List<Map<String, Object>> tickets(@RequestParam(required = false) String city) {
        if (city != null && !city.isBlank()) {
            return jdbc.queryForList(
                "SELECT * FROM attraction_tickets WHERE LOWER(city) LIKE LOWER(?) ORDER BY ticket_price ASC",
                "%" + city.trim() + "%"
            );
        }
        return jdbc.queryForList("SELECT * FROM attraction_tickets ORDER BY ticket_price ASC");
    }

    @GetMapping("/search")
    public Map<String, Object> search(@RequestParam(defaultValue = "") String q) {
        String like = "%" + q.trim().toLowerCase() + "%";
        List<Map<String, Object>> attractions = jdbc.queryForList(
            "SELECT * FROM attractions WHERE LOWER(name) LIKE ? OR LOWER(location) LIKE ? LIMIT 10",
            like, like
        );
        List<Map<String, Object>> hotels = jdbc.queryForList(
            "SELECT * FROM hotels WHERE LOWER(name) LIKE ? OR LOWER(city) LIKE ? LIMIT 10",
            like, like
        );
        List<Map<String, Object>> tickets = jdbc.queryForList(
            "SELECT * FROM attraction_tickets WHERE LOWER(attraction_name) LIKE ? OR LOWER(city) LIKE ? LIMIT 10",
            like, like
        );
        return Map.of(
            "attractions", attractions,
            "hotels", hotels,
            "tickets", tickets
        );
    }
}
