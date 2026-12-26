package com.travelbuddy.controller;

import com.travelbuddy.service.AuthJwtService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Read-only overview data for the standalone admin dashboard.
 * Requires a valid JWT whose role claim is ADMIN.
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final JdbcTemplate jdbc;
    private final AuthJwtService jwtService;

    public AdminController(JdbcTemplate jdbc, AuthJwtService jwtService) {
        this.jdbc = jdbc;
        this.jwtService = jwtService;
    }

    @GetMapping("/overview")
    public ResponseEntity<Map<String, Object>> overview(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Missing Bearer token"));
        }
        Map<String, Object> claims = jwtService.verifyToken(authHeader.substring(7).trim());
        if (claims == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Invalid or expired token"));
        }
        String role = String.valueOf(claims.get("role")).toUpperCase(Locale.ROOT);
        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Admin access required"));
        }

        double hotelRevenue = sum("SELECT COALESCE(SUM(total_price), 0) FROM hotel_bookings WHERE LOWER(status) = 'confirmed'");
        double ticketRevenue = sum("SELECT COALESCE(SUM(total_price), 0) FROM ticket_bookings WHERE LOWER(status) = 'confirmed'");

        List<Map<String, Object>> recentHotels = jdbc.queryForList("""
            SELECT hb.booking_id, COALESCE(u.name, 'Guest') AS user_name,
                   COALESCE(h.name, 'Hotel') AS hotel_name, COALESCE(h.city, '') AS city,
                   hb.check_in, hb.check_out, hb.guests, hb.rooms, hb.total_price, hb.status
            FROM hotel_bookings hb
            LEFT JOIN users u ON hb.user_id = u.user_id
            LEFT JOIN hotels h ON hb.hotel_id = h.hotel_id
            ORDER BY hb.booking_id DESC LIMIT 10
            """);

        List<Map<String, Object>> recentTickets = jdbc.queryForList("""
            SELECT tb.booking_id, COALESCE(u.name, 'Guest') AS user_name,
                   COALESCE(t.attraction_name, 'Attraction') AS attraction_name, COALESCE(t.city, '') AS city,
                   tb.visit_date, tb.quantity, tb.total_price, tb.status
            FROM ticket_bookings tb
            LEFT JOIN users u ON tb.user_id = u.user_id
            LEFT JOIN attraction_tickets t ON tb.ticket_id = t.ticket_id
            ORDER BY tb.booking_id DESC LIMIT 10
            """);

        List<Map<String, Object>> recentReviews = jdbc.queryForList("""
            SELECT review_id, author_name, place_name, rating, review_text, helpful_count, created_at
            FROM reviews ORDER BY review_id DESC LIMIT 10
            """);

        List<Map<String, Object>> users = jdbc.queryForList("""
            SELECT user_id, name, email, COALESCE(role, 'USER') AS role, created_at
            FROM users ORDER BY user_id DESC LIMIT 50
            """);

        return ResponseEntity.ok(Map.of(
            "stats", Map.of(
                "users", count("SELECT COUNT(*) FROM users"),
                "hotelBookings", count("SELECT COUNT(*) FROM hotel_bookings"),
                "ticketBookings", count("SELECT COUNT(*) FROM ticket_bookings"),
                "reviews", count("SELECT COUNT(*) FROM reviews"),
                "attractions", count("SELECT COUNT(*) FROM attractions"),
                "hotels", count("SELECT COUNT(*) FROM hotels"),
                "tickets", count("SELECT COUNT(*) FROM attraction_tickets"),
                "revenue", hotelRevenue + ticketRevenue
            ),
            "recentHotelBookings", recentHotels,
            "recentTicketBookings", recentTickets,
            "recentReviews", recentReviews,
            "users", users
        ));
    }

    private int count(String sql) {
        Integer value = jdbc.queryForObject(sql, Integer.class);
        return value != null ? value : 0;
    }

    private double sum(String sql) {
        Double value = jdbc.queryForObject(sql, Double.class);
        return value != null ? value : 0.0;
    }
}
