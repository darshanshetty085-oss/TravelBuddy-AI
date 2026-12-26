package com.travelbuddy.controller;

import com.travelbuddy.service.AuthJwtService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final JdbcTemplate jdbc;
    private final AuthJwtService jwtService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AuthController(JdbcTemplate jdbc, AuthJwtService jwtService) {
        this.jdbc = jdbc;
        this.jwtService = jwtService;
    }

    public record RegisterRequest(String name, String email, String password) {}
    public record LoginRequest(String email, String password) {}

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@RequestBody RegisterRequest req) {
        if (req == null || isBlank(req.name()) || isBlank(req.email()) || isBlank(req.password())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Name, email, and password are required"));
        }
        String email = req.email().trim().toLowerCase();
        String name = req.name().trim();
        Integer existing = jdbc.queryForObject(
            "SELECT COUNT(*) FROM users WHERE LOWER(email) = LOWER(?)", Integer.class, email
        );
        if (existing != null && existing > 0) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "Email is already registered"));
        }
        String hash = passwordEncoder.encode(req.password());
        jdbc.update(
            "INSERT INTO users (name, email, password, role) VALUES (?, ?, ?, ?)",
            name, email, hash, "USER"
        );
        Integer userId = jdbc.queryForObject(
            "SELECT user_id FROM users WHERE LOWER(email) = LOWER(?)", Integer.class, email
        );
        int uid = userId != null ? userId : 0;
        String token = jwtService.issueToken(uid, name, email, "USER");
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
            "success", true,
            "token", token,
            "user", Map.of("userId", uid, "name", name, "email", email, "role", "USER")
        ));
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody LoginRequest req) {
        if (req == null || isBlank(req.email()) || isBlank(req.password())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Email and password are required"));
        }
        return authenticate(req, false);
    }

    @PostMapping("/admin/login")
    public ResponseEntity<Map<String, Object>> adminLogin(@RequestBody LoginRequest req) {
        if (req == null || isBlank(req.email()) || isBlank(req.password())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Email and password are required"));
        }
        return authenticate(req, true);
    }

    private ResponseEntity<Map<String, Object>> authenticate(LoginRequest req, boolean requireAdmin) {
        List<Map<String, Object>> rows = jdbc.queryForList(
            "SELECT user_id, name, email, password, COALESCE(role, 'USER') AS role FROM users WHERE LOWER(email) = LOWER(?)",
            req.email().trim()
        );
        if (rows.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Invalid email or password"));
        }
        Map<String, Object> user = rows.get(0);
        String storedHash = String.valueOf(user.get("password"));
        if (!passwordEncoder.matches(req.password(), storedHash)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Invalid email or password"));
        }
        String role = String.valueOf(user.get("role")).toUpperCase();
        if (requireAdmin && !"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "This account does not have admin access"));
        }
        int uid = ((Number) user.get("user_id")).intValue();
        String name = String.valueOf(user.get("name"));
        String email = String.valueOf(user.get("email"));
        String token = jwtService.issueToken(uid, name, email, role);
        return ResponseEntity.ok(Map.of(
            "success", true,
            "token", token,
            "user", Map.of("userId", uid, "name", name, "email", email, "role", role)
        ));
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> currentUser(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Missing Bearer token"));
        }
        Map<String, Object> claims = jwtService.verifyToken(authHeader.substring(7).trim());
        if (claims == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Invalid or expired token"));
        }
        return ResponseEntity.ok(Map.of("authenticated", true, "claims", claims));
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
