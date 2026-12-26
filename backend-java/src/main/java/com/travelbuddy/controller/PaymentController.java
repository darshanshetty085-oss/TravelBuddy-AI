package com.travelbuddy.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lightweight UPI payment order API used by the PaymentDashboard screen.
 * Creates a UPI intent URI (rendered as a QR code) and tracks the order status in memory.
 */
@RestController
@RequestMapping("/api/payment")
public class PaymentController {

    private static final String UPI_ID = "travelbuddy@upi";

    private final Map<String, Order> orders = new ConcurrentHashMap<>();

    public record CreateOrderRequest(Object amount, Object userId, String psp) {}

    private static final class Order {
        final String orderId;
        final double amount;
        final String psp;
        final String intentUrl;
        final Instant createdAt = Instant.now();
        volatile String status = "PENDING";

        Order(String orderId, double amount, String psp, String intentUrl) {
            this.orderId = orderId;
            this.amount = amount;
            this.psp = psp;
            this.intentUrl = intentUrl;
        }
    }

    @PostMapping("/create-order")
    public ResponseEntity<Map<String, Object>> createOrder(@RequestBody(required = false) CreateOrderRequest req) {
        double amount = parseAmount(req != null ? req.amount() : null);
        if (!Double.isFinite(amount) || amount <= 0) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "error", "amount must be greater than 0"));
        }
        String psp = req != null && req.psp() != null && !req.psp().isBlank()
            ? req.psp().trim().toUpperCase(Locale.ROOT)
            : "PHONEPE";
        if (!psp.equals("PHONEPE") && !psp.equals("PAYTM")) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "error", "psp must be PHONEPE or PAYTM"));
        }
        String orderId = "TB" + System.currentTimeMillis()
            + UUID.randomUUID().toString().substring(0, 4).toUpperCase(Locale.ROOT);
        String intentUrl = "upi://pay?pa=" + UPI_ID
            + "&pn=TravelBuddy"
            + "&tr=" + orderId
            + "&am=" + String.format(Locale.ROOT, "%.2f", amount)
            + "&cu=INR"
            + "&tn=TravelBuddy%20Booking";
        orders.put(orderId, new Order(orderId, amount, psp, intentUrl));
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
            "success", true,
            "orderId", orderId,
            "psp", psp,
            "amount", amount,
            "status", "PENDING",
            "pspResponse", Map.of(
                "data", Map.of(
                    "instrumentResponse", Map.of("intentUrl", intentUrl)
                )
            )
        ));
    }

    @GetMapping("/status/{orderId}")
    public ResponseEntity<Map<String, Object>> status(@PathVariable String orderId) {
        Order order = orders.get(orderId);
        if (order == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Payment order not found"));
        }
        return ResponseEntity.ok(Map.of(
            "orderId", order.orderId,
            "status", order.status,
            "amount", order.amount,
            "psp", order.psp
        ));
    }

    /**
     * Marks a pending order as paid. Used by the demo QR flow after the traveler confirms payment.
     */
    @PostMapping("/confirm/{orderId}")
    public ResponseEntity<Map<String, Object>> confirm(@PathVariable String orderId) {
        Order order = orders.get(orderId);
        if (order == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Payment order not found"));
        }
        order.status = "SUCCESS";
        return ResponseEntity.ok(Map.of(
            "success", true,
            "orderId", order.orderId,
            "status", order.status
        ));
    }

    private static double parseAmount(Object raw) {
        if (raw instanceof Number n) return n.doubleValue();
        try {
            return raw != null ? Double.parseDouble(String.valueOf(raw).trim()) : 0.0;
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }
}
