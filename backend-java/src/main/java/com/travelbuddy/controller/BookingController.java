package com.travelbuddy.controller;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class BookingController {

    private final JdbcTemplate jdbc;

    public BookingController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record HotelBookingRequest(
            Integer userId, Integer hotelId, String checkIn, String checkOut,
            Integer guests, Integer rooms, String paymentMethod) {}

    public record TicketBookingRequest(
            Integer userId, Integer ticketId, String visitDate,
            Integer quantity, String paymentMethod) {}

    @CacheEvict(value = "hotels", allEntries = true)
    @PostMapping("/bookings/hotel")
    public ResponseEntity<Map<String, Object>> bookHotel(@RequestBody HotelBookingRequest req) {
        if (req == null || req.hotelId() == null || req.checkIn() == null || req.checkOut() == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "hotelId, checkIn, and checkOut are required"));
        }
        LocalDate checkIn;
        LocalDate checkOut;
        try {
            checkIn = LocalDate.parse(req.checkIn());
            checkOut = LocalDate.parse(req.checkOut());
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Dates must use the YYYY-MM-DD format"));
        }
        if (!checkOut.isAfter(checkIn)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Check-out date must be after check-in date"));
        }
        List<Map<String, Object>> found = jdbc.queryForList(
            "SELECT price_per_night, available_rooms FROM hotels WHERE hotel_id = ?", req.hotelId()
        );
        if (found.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Hotel not found"));
        }
        int rooms = req.rooms() != null && req.rooms() > 0 ? req.rooms() : 1;
        int guests = req.guests() != null && req.guests() > 0 ? req.guests() : 1;
        int available = ((Number) found.get(0).get("available_rooms")).intValue();
        if (available < rooms) {
            return ResponseEntity.badRequest().body(Map.of("error", "Not enough rooms available"));
        }

        long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
        double pricePerNight = ((Number) found.get(0).get("price_per_night")).doubleValue();
        double totalPrice = nights * rooms * pricePerNight;

        jdbc.update(
            """
            INSERT INTO hotel_bookings (user_id, hotel_id, check_in, check_out, guests, rooms, total_price, status, payment_method)
            VALUES (?, ?, ?, ?, ?, ?, ?, 'confirmed', ?)
            """,
            req.userId(), req.hotelId(), req.checkIn(), req.checkOut(), guests, rooms, totalPrice,
            req.paymentMethod() != null ? req.paymentMethod() : "UPI"
        );
        jdbc.update("UPDATE hotels SET available_rooms = available_rooms - ? WHERE hotel_id = ?", rooms, req.hotelId());

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
            "success", true,
            "totalPrice", totalPrice,
            "nights", nights
        ));
    }

    @CacheEvict(value = "tickets", allEntries = true)
    @PostMapping("/bookings/ticket")
    public ResponseEntity<Map<String, Object>> bookTicket(@RequestBody TicketBookingRequest req) {
        if (req == null || req.ticketId() == null || req.visitDate() == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "ticketId and visitDate are required"));
        }
        List<Map<String, Object>> found = jdbc.queryForList(
            "SELECT ticket_price, available_slots FROM attraction_tickets WHERE ticket_id = ?", req.ticketId()
        );
        if (found.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Ticket not found"));
        }
        int qty = req.quantity() != null && req.quantity() > 0 ? req.quantity() : 1;
        int slots = ((Number) found.get(0).get("available_slots")).intValue();
        if (slots < qty) {
            return ResponseEntity.badRequest().body(Map.of("error", "Not enough ticket slots available"));
        }

        double price = ((Number) found.get(0).get("ticket_price")).doubleValue();
        double totalPrice = price * qty;

        jdbc.update(
            """
            INSERT INTO ticket_bookings (user_id, ticket_id, visit_date, quantity, total_price, status, payment_method)
            VALUES (?, ?, ?, ?, ?, 'confirmed', ?)
            """,
            req.userId(), req.ticketId(), req.visitDate(), qty, totalPrice,
            req.paymentMethod() != null ? req.paymentMethod() : "UPI"
        );
        jdbc.update("UPDATE attraction_tickets SET available_slots = available_slots - ? WHERE ticket_id = ?", qty, req.ticketId());

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
            "success", true,
            "totalPrice", totalPrice
        ));
    }

    @GetMapping("/my-bookings")
    public Map<String, Object> myBookings(@RequestParam(required = false) Integer userId) {
        List<Map<String, Object>> hotelBookings = userId != null
            ? jdbc.queryForList(
                "SELECT hb.*, h.name AS hotel_name, h.city FROM hotel_bookings hb LEFT JOIN hotels h ON hb.hotel_id = h.hotel_id WHERE hb.user_id = ? ORDER BY hb.booking_id DESC",
                userId)
            : jdbc.queryForList(
                "SELECT hb.*, h.name AS hotel_name, h.city FROM hotel_bookings hb LEFT JOIN hotels h ON hb.hotel_id = h.hotel_id ORDER BY hb.booking_id DESC LIMIT 50");

        List<Map<String, Object>> ticketBookings = userId != null
            ? jdbc.queryForList(
                "SELECT tb.*, t.attraction_name, t.city FROM ticket_bookings tb LEFT JOIN attraction_tickets t ON tb.ticket_id = t.ticket_id WHERE tb.user_id = ? ORDER BY tb.booking_id DESC",
                userId)
            : jdbc.queryForList(
                "SELECT tb.*, t.attraction_name, t.city FROM ticket_bookings tb LEFT JOIN attraction_tickets t ON tb.ticket_id = t.ticket_id ORDER BY tb.booking_id DESC LIMIT 50");

        return Map.of("hotelBookings", hotelBookings, "ticketBookings", ticketBookings);
    }

    @CacheEvict(value = {"hotels", "tickets"}, allEntries = true)
    @PostMapping("/bookings/cancel/{type}/{bookingId}")
    public ResponseEntity<Map<String, Object>> cancelBooking(@PathVariable String type, @PathVariable int bookingId) {
        String table = switch (type.toLowerCase()) {
            case "hotel" -> "hotel_bookings";
            case "ticket" -> "ticket_bookings";
            default -> null;
        };
        if (table == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid booking type"));
        }
        List<Map<String, Object>> rows = jdbc.queryForList(
            "SELECT * FROM " + table + " WHERE booking_id = ?", bookingId
        );
        if (rows.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Booking not found"));
        }
        Map<String, Object> booking = rows.get(0);
        if ("cancelled".equalsIgnoreCase(String.valueOf(booking.get("status")))) {
            return ResponseEntity.ok(Map.of("success", true, "alreadyCancelled", true));
        }

        jdbc.update("UPDATE " + table + " SET status = 'cancelled' WHERE booking_id = ?", bookingId);
        // Give the room or ticket slot back to the catalog on cancellation.
        if ("hotel_bookings".equals(table)) {
            int rooms = booking.get("rooms") instanceof Number n ? n.intValue() : 1;
            jdbc.update("UPDATE hotels SET available_rooms = available_rooms + ? WHERE hotel_id = ?", rooms, booking.get("hotel_id"));
        } else {
            int quantity = booking.get("quantity") instanceof Number n ? n.intValue() : 1;
            jdbc.update("UPDATE attraction_tickets SET available_slots = available_slots + ? WHERE ticket_id = ?", quantity, booking.get("ticket_id"));
        }
        return ResponseEntity.ok(Map.of("success", true));
    }
}
