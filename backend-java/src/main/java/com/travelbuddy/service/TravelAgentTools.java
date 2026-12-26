package com.travelbuddy.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * AI Agent tool registry exposing TravelBuddy actions with JSON Schema descriptors.
 * Used both internally by agent flows and externally via {@code McpServerController} (/mcp).
 */
@Service
public class TravelAgentTools {

    private final TravelRagService ragService;
    private final JdbcTemplate jdbc;

    public TravelAgentTools(TravelRagService ragService, JdbcTemplate jdbc) {
        this.ragService = ragService;
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> listToolSchemas() {
        return List.of(
            toolSchema(
                "search_destinations",
                "Semantic RAG search across Indian travel guides, FAQs, and attractions.",
                Map.of(
                    "query", prop("string", "Natural-language travel question or destination"),
                    "topK", prop("integer", "Maximum number of results to return (default 3)")
                ),
                List.of("query")
            ),
            toolSchema(
                "find_hotels",
                "Search available hotels in the database by city and optional max price per night (INR).",
                Map.of(
                    "city", prop("string", "Optional city name filter (e.g., Mumbai)"),
                    "maxPrice", prop("number", "Optional max nightly rate in INR")
                ),
                List.of()
            ),
            toolSchema(
                "find_tickets",
                "Search bookable attraction tickets by city.",
                Map.of(
                    "city", prop("string", "Optional city name filter")
                ),
                List.of()
            ),
            toolSchema(
                "book_hotel",
                "Book a hotel stay and update room availability.",
                Map.of(
                    "hotelId", prop("integer", "Hotel ID from find_hotels"),
                    "checkIn", prop("string", "Check-in date (YYYY-MM-DD)"),
                    "checkOut", prop("string", "Check-out date (YYYY-MM-DD)"),
                    "guests", prop("integer", "Number of guests"),
                    "rooms", prop("integer", "Number of rooms")
                ),
                List.of("hotelId", "checkIn", "checkOut")
            ),
            toolSchema(
                "estimate_trip_budget",
                "Calculate an estimated India trip budget in INR and USD.",
                Map.of(
                    "days", prop("integer", "Number of days"),
                    "travelers", prop("integer", "Number of travelers"),
                    "tier", prop("string", "Travel style: budget, mid, or luxury")
                ),
                List.of("days", "travelers")
            ),
            toolSchema(
                "get_tourist_sos",
                "Return official India emergency and tourist helpline numbers.",
                Map.of(),
                List.of()
            )
        );
    }

    public Map<String, Object> invokeTool(String name, Map<String, Object> args) {
        Map<String, Object> safeArgs = args != null ? args : Map.of();
        return switch (name) {
            case "search_destinations" -> {
                String query = str(safeArgs.get("query"));
                int topK = intVal(safeArgs.get("topK"), 3);
                List<TravelRagService.RetrievedChunk> hits = ragService.retrieve(query, topK);
                List<Map<String, Object>> results = new ArrayList<>();
                for (TravelRagService.RetrievedChunk h : hits) {
                    results.add(Map.of(
                        "title", h.document().title(),
                        "source", h.document().source(),
                        "score", h.score(),
                        "snippet", h.document().content().length() > 350
                            ? h.document().content().substring(0, 350) + "..."
                            : h.document().content()
                    ));
                }
                yield Map.of("query", query, "results", results);
            }
            case "find_hotels" -> {
                String city = str(safeArgs.get("city"));
                Double maxPrice = safeArgs.get("maxPrice") instanceof Number n ? n.doubleValue() : null;
                List<Map<String, Object>> hotels = jdbc.queryForList(
                    "SELECT hotel_id, name, location, city, price_per_night, rating, available_rooms FROM hotels WHERE available_rooms > 0 ORDER BY rating DESC"
                );
                List<Map<String, Object>> filtered = new ArrayList<>();
                for (Map<String, Object> h : hotels) {
                    if (!city.isBlank() && !str(h.get("city")).toLowerCase(Locale.ROOT).contains(city.toLowerCase(Locale.ROOT))) {
                        continue;
                    }
                    double price = h.get("price_per_night") instanceof Number n ? n.doubleValue() : 0.0;
                    if (maxPrice != null && price > maxPrice) {
                        continue;
                    }
                    filtered.add(h);
                }
                yield Map.of("count", filtered.size(), "hotels", filtered);
            }
            case "find_tickets" -> {
                String city = str(safeArgs.get("city"));
                List<Map<String, Object>> tickets = city.isBlank()
                    ? jdbc.queryForList("SELECT ticket_id, attraction_name, location, city, ticket_price, opening_time, closing_time, available_slots FROM attraction_tickets WHERE available_slots > 0 ORDER BY ticket_price ASC")
                    : jdbc.queryForList("SELECT ticket_id, attraction_name, location, city, ticket_price, opening_time, closing_time, available_slots FROM attraction_tickets WHERE available_slots > 0 AND LOWER(city) LIKE LOWER(?) ORDER BY ticket_price ASC", "%" + city + "%");
                yield Map.of("count", tickets.size(), "tickets", tickets);
            }
            case "book_hotel" -> {
                int hotelId = intVal(safeArgs.get("hotelId"), -1);
                String checkIn = str(safeArgs.get("checkIn"));
                String checkOut = str(safeArgs.get("checkOut"));
                int guests = intVal(safeArgs.get("guests"), 2);
                int rooms = intVal(safeArgs.get("rooms"), 1);
                List<Map<String, Object>> found = jdbc.queryForList(
                    "SELECT name, price_per_night, available_rooms FROM hotels WHERE hotel_id = ?", hotelId
                );
                if (found.isEmpty()) {
                    yield Map.of("success", false, "error", "Hotel not found");
                }
                int available = ((Number) found.get(0).get("available_rooms")).intValue();
                if (available < rooms) {
                    yield Map.of("success", false, "error", "Not enough rooms available");
                }
                long nights = Math.max(1, ChronoUnit.DAYS.between(LocalDate.parse(checkIn), LocalDate.parse(checkOut)));
                double price = ((Number) found.get(0).get("price_per_night")).doubleValue();
                double total = nights * rooms * price;
                jdbc.update(
                    "INSERT INTO hotel_bookings (hotel_id, check_in, check_out, guests, rooms, total_price, status, payment_method) VALUES (?, ?, ?, ?, ?, ?, 'confirmed', 'MCP-AGENT')",
                    hotelId, checkIn, checkOut, guests, rooms, total
                );
                jdbc.update("UPDATE hotels SET available_rooms = available_rooms - ? WHERE hotel_id = ?", rooms, hotelId);
                yield Map.of("success", true, "hotel", found.get(0).get("name"), "nights", nights, "totalInr", total);
            }
            case "estimate_trip_budget" -> {
                int days = Math.max(1, intVal(safeArgs.get("days"), 5));
                int travelers = Math.max(1, intVal(safeArgs.get("travelers"), 2));
                String tier = str(safeArgs.get("tier")).toLowerCase(Locale.ROOT);
                int daily = switch (tier) {
                    case "budget" -> 2000;
                    case "luxury" -> 12500;
                    default -> 5000;
                };
                int totalInr = days * travelers * daily;
                yield Map.of(
                    "days", days,
                    "travelers", travelers,
                    "tier", tier.isBlank() ? "mid" : tier,
                    "perPersonDailyInr", daily,
                    "totalInr", totalInr,
                    "totalUsdApprox", Math.round(totalInr * 0.0119)
                );
            }
            case "get_tourist_sos" -> Map.of(
                "nationalEmergency", "112",
                "incredibleIndiaTouristHelpline", "1363",
                "ambulance", "108",
                "railwayInquiry", "139",
                "womenHelpline", "1091"
            );
            default -> throw new IllegalArgumentException("Unknown tool: " + name);
        };
    }

    private static Map<String, Object> toolSchema(String name, String description, Map<String, Object> properties, List<String> required) {
        return Map.of(
            "name", name,
            "description", description,
            "inputSchema", Map.of(
                "type", "object",
                "properties", properties,
                "required", required
            )
        );
    }

    private static Map<String, Object> prop(String type, String description) {
        return Map.of("type", type, "description", description);
    }

    private static String str(Object val) {
        return val == null ? "" : String.valueOf(val).trim();
    }

    private static int intVal(Object val, int fallback) {
        if (val instanceof Number n) return n.intValue();
        try {
            return val != null ? Integer.parseInt(String.valueOf(val).trim()) : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
