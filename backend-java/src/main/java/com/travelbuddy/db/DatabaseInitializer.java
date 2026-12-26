package com.travelbuddy.db;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.sql.DataSource;

/**
 * Ensures all SQLite or PostgreSQL (with pgvector) tables exist and seeds initial travel data
 * from bundled JSON files when tables are empty.
 */
@Component
public class DatabaseInitializer {

    private static final Logger log = LoggerFactory.getLogger(DatabaseInitializer.class);

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;
    private final String adminEmail;
    private final String adminPassword;

    public DatabaseInitializer(JdbcTemplate jdbc, ObjectMapper objectMapper,
            @Value("${app.admin.email:admin@travelbuddy.local}") String adminEmail,
            @Value("${app.admin.password:}") String adminPassword) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @PostConstruct
    public void initialize() {
        boolean isPostgres = detectPostgres();
        createTables(isPostgres);
        seedKnowledgeIfEmpty();
        seedAttractions();
        seedHotels();
        seedTicketsIfEmpty();
        seedReviewsIfEmpty();
        seedAdminIfMissing();
        seedDemoUserAndBookings();
    }

    private boolean detectPostgres() {
        DataSource ds = jdbc.getDataSource();
        if (ds == null) return false;
        try (Connection conn = ds.getConnection()) {
            String product = conn.getMetaData().getDatabaseProductName();
            return product != null && product.toLowerCase(Locale.ROOT).contains("postgres");
        } catch (Exception e) {
            log.warn("Could not detect database vendor, assuming SQLite: {}", e.getMessage());
            return false;
        }
    }

    private void createTables(boolean isPostgres) {
        String idType = isPostgres ? "SERIAL PRIMARY KEY" : "INTEGER PRIMARY KEY AUTOINCREMENT";
        if (isPostgres) {
            try {
                jdbc.execute("CREATE EXTENSION IF NOT EXISTS vector");
            } catch (Exception e) {
                log.warn("Could not enable pgvector extension: {}", e.getMessage());
            }
        } else {
            jdbc.execute("PRAGMA foreign_keys = ON");
        }

        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS users (
                user_id %s,
                name TEXT NOT NULL,
                email TEXT UNIQUE NOT NULL,
                password TEXT NOT NULL,
                role TEXT NOT NULL DEFAULT 'USER',
                preferences TEXT,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
            """.formatted(idType));

        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS attractions (
                attr_id %s,
                name TEXT NOT NULL,
                location TEXT NOT NULL,
                description TEXT,
                category TEXT,
                timings TEXT,
                entry_fee REAL DEFAULT 0,
                image_url TEXT,
                rating REAL,
                latitude REAL,
                longitude REAL
            )
            """.formatted(idType));

        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS destination_knowledge (
                knowledge_id %s,
                category TEXT NOT NULL,
                keywords TEXT NOT NULL,
                question TEXT NOT NULL,
                answer TEXT NOT NULL,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
            """.formatted(idType));

        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS hotels (
                hotel_id %s,
                name TEXT NOT NULL,
                location TEXT NOT NULL,
                city TEXT NOT NULL,
                description TEXT,
                price_per_night REAL NOT NULL,
                rating REAL,
                amenities TEXT,
                image_url TEXT,
                available_rooms INTEGER DEFAULT 10,
                latitude REAL,
                longitude REAL,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
            """.formatted(idType));

        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS attraction_tickets (
                ticket_id %s,
                attraction_name TEXT NOT NULL,
                location TEXT NOT NULL,
                city TEXT NOT NULL,
                description TEXT,
                ticket_price REAL NOT NULL,
                ticket_type TEXT DEFAULT 'adult',
                available_slots INTEGER DEFAULT 100,
                opening_time TEXT,
                closing_time TEXT,
                image_url TEXT,
                category TEXT,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
            """.formatted(idType));

        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS hotel_bookings (
                booking_id %s,
                user_id INTEGER,
                hotel_id INTEGER NOT NULL,
                check_in TEXT NOT NULL,
                check_out TEXT NOT NULL,
                guests INTEGER DEFAULT 1,
                rooms INTEGER DEFAULT 1,
                total_price REAL NOT NULL,
                status TEXT DEFAULT 'confirmed',
                payment_method TEXT,
                payment_reference TEXT,
                booking_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
            """.formatted(idType));

        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS ticket_bookings (
                booking_id %s,
                user_id INTEGER,
                ticket_id INTEGER NOT NULL,
                visit_date TEXT NOT NULL,
                quantity INTEGER DEFAULT 1,
                total_price REAL NOT NULL,
                status TEXT DEFAULT 'confirmed',
                payment_method TEXT,
                payment_reference TEXT,
                booking_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
            """.formatted(idType));

        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS reviews (
                review_id %s,
                user_id INTEGER,
                author_name TEXT DEFAULT 'Traveler',
                place_id INTEGER,
                place_name TEXT,
                place_type TEXT DEFAULT 'attraction',
                rating INTEGER NOT NULL CHECK (rating >= 1 AND rating <= 5),
                review_text TEXT,
                visit_date TEXT,
                status TEXT DEFAULT 'approved',
                helpful_count INTEGER DEFAULT 0,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
            """.formatted(idType));

        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS chat_history (
                chat_id %s,
                user_id INTEGER,
                user_message TEXT,
                bot_response TEXT,
                timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
            """.formatted(idType));

        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS shared_itineraries (
                share_id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                content TEXT NOT NULL,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
            """);

        ensureColumn("users", "role", "TEXT NOT NULL DEFAULT 'USER'", isPostgres);
        ensureColumn("reviews", "author_name", "TEXT DEFAULT 'Traveler'", isPostgres);
        ensureColumn("reviews", "place_name", "TEXT", isPostgres);
    }

    private void ensureColumn(String table, String column, String definition, boolean isPostgres) {
        try {
            if (isPostgres) {
                jdbc.execute("ALTER TABLE " + table + " ADD COLUMN IF NOT EXISTS " + column + " " + definition);
            } else {
                jdbc.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
            }
        } catch (Exception ignored) {
            // Column already exists
        }
    }

    private int countTable(String table) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
        return count != null ? count : 0;
    }

    private List<Map<String, Object>> readSeedJson(String resourcePath) {
        try (InputStream is = new ClassPathResource(resourcePath).getInputStream()) {
            return objectMapper.readValue(is, new TypeReference<>() {});
        } catch (Exception e) {
            log.warn("Could not read seed file {}: {}", resourcePath, e.getMessage());
            return List.of();
        }
    }

    private void seedKnowledgeIfEmpty() {
        if (countTable("destination_knowledge") > 0) return;
        List<Map<String, Object>> rows = readSeedJson("seed/destination_knowledge.json");
        for (Map<String, Object> row : rows) {
            jdbc.update(
                "INSERT INTO destination_knowledge (category, keywords, question, answer) VALUES (?, ?, ?, ?)",
                str(row.get("category")), str(row.get("keywords")), str(row.get("question")), str(row.get("answer"))
            );
        }
        log.info("Seeded {} destination_knowledge rows", rows.size());
    }

    /**
     * Inserts missing attractions and fills photo URLs on existing rows, so older
     * databases pick up new seed data without being rebuilt.
     */
    private void seedAttractions() {
        List<Map<String, Object>> rows = readSeedJson("seed/attractions.json");
        int inserted = 0;
        int photos = 0;
        for (Map<String, Object> row : rows) {
            String name = str(row.get("name"));
            Integer existing = jdbc.queryForObject(
                "SELECT COUNT(*) FROM attractions WHERE name = ?", Integer.class, name
            );
            String image = row.get("image_url") == null ? "" : String.valueOf(row.get("image_url"));
            if (existing != null && existing > 0) {
                if (!image.isBlank()) {
                    photos += jdbc.update(
                        "UPDATE attractions SET image_url = ? WHERE name = ? AND (image_url IS NULL OR image_url = '')",
                        image, name
                    );
                }
                continue;
            }
            jdbc.update(
                """
                INSERT INTO attractions (name, location, description, category, timings, entry_fee, image_url, rating, latitude, longitude)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                name, str(row.get("location")), str(row.get("description")),
                str(row.get("category")), str(row.get("timings")), num(row.get("entry_fee"), 0.0),
                row.get("image_url"), num(row.get("rating"), 4.5),
                nullableNum(row.get("latitude")), nullableNum(row.get("longitude"))
            );
            inserted++;
        }
        log.info("Attractions synced: {} inserted, {} photo updates", inserted, photos);
    }

    /** Inserts hotels from the seed file that are not in the database yet. */
    private void seedHotels() {
        List<Map<String, Object>> rows = readSeedJson("seed/hotels.json");
        int inserted = 0;
        for (Map<String, Object> row : rows) {
            String name = str(row.get("name"));
            Integer existing = jdbc.queryForObject(
                "SELECT COUNT(*) FROM hotels WHERE name = ?", Integer.class, name
            );
            if (existing != null && existing > 0) continue;
            jdbc.update(
                """
                INSERT INTO hotels (name, location, city, description, price_per_night, rating, amenities, image_url, available_rooms, latitude, longitude)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                name, str(row.get("location")), str(row.get("city")),
                str(row.get("description")), num(row.get("price_per_night"), 2500.0),
                num(row.get("rating"), 4.2), str(row.get("amenities")), str(row.get("image_url")),
                intVal(row.get("available_rooms"), 10), nullableNum(row.get("latitude")), nullableNum(row.get("longitude"))
            );
            inserted++;
        }
        if (inserted > 0) log.info("Seeded {} new hotels", inserted);
    }

    /** Adds sample community reviews when the reviews table is empty. */
    private void seedReviewsIfEmpty() {
        if (countTable("reviews") > 0) return;
        List<Map<String, Object>> rows = readSeedJson("seed/reviews.json");
        for (Map<String, Object> row : rows) {
            String placeName = str(row.get("place_name"));
            Integer placeId = null;
            try {
                placeId = jdbc.queryForObject(
                    "SELECT attr_id FROM attractions WHERE name = ? LIMIT 1", Integer.class, placeName
                );
            } catch (Exception ignored) {
                // Review still works without a linked attraction id
            }
            jdbc.update(
                """
                INSERT INTO reviews (user_id, author_name, place_id, place_name, place_type, rating, review_text, visit_date, status, helpful_count)
                VALUES (0, ?, ?, ?, 'attraction', ?, ?, ?, 'approved', ?)
                """,
                str(row.get("author_name")), placeId, placeName,
                intVal(row.get("rating"), 5), str(row.get("review_text")),
                str(row.get("visit_date")), intVal(row.get("helpful_count"), 0)
            );
        }
        log.info("Seeded {} sample community reviews", rows.size());
    }

    private void seedTicketsIfEmpty() {
        if (countTable("attraction_tickets") > 0) return;
        List<Map<String, Object>> rows = readSeedJson("seed/attraction_tickets.json");
        for (Map<String, Object> row : rows) {
            jdbc.update(
                """
                INSERT INTO attraction_tickets (attraction_name, location, city, description, ticket_price, ticket_type, available_slots, opening_time, closing_time, image_url, category)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                str(row.get("attraction_name")), str(row.get("location")), str(row.get("city")),
                str(row.get("description")), num(row.get("ticket_price"), 100.0),
                str(row.getOrDefault("ticket_type", "adult")), intVal(row.get("available_slots"), 100),
                str(row.get("opening_time")), str(row.get("closing_time")),
                str(row.get("image_url")), str(row.get("category"))
            );
        }
        log.info("Seeded {} attraction_tickets rows", rows.size());
    }

    private void seedAdminIfMissing() {
        if (adminPassword == null || adminPassword.isBlank()) {
            log.warn("Admin seeding is disabled: ADMIN_PASSWORD is not set");
            return;
        }
        String email = (adminEmail == null || adminEmail.isBlank())
                ? "admin@travelbuddy.local" : adminEmail.trim();
        Integer existing = jdbc.queryForObject(
                "SELECT COUNT(*) FROM users WHERE LOWER(email) = LOWER(?)", Integer.class, email
        );
        String hash = new BCryptPasswordEncoder().encode(adminPassword);
        if (existing != null && existing > 0) {
            jdbc.update(
                    "UPDATE users SET password = ?, role = 'ADMIN' WHERE LOWER(email) = LOWER(?)",
                    hash, email
            );
            log.info("Rotated admin user {} password from environment", email);
            return;
        }
        jdbc.update(
                "INSERT INTO users (name, email, password, role) VALUES (?, ?, ?, ?)",
                "TravelBuddy Admin", email, hash, "ADMIN"
        );
        log.info("Seeded admin user {} from environment", email);
    }

    /**
     * Creates the public demo traveler used by the "Try Demo Login" button and
     * gives it one hotel booking and one ticket booking so My Bookings is not empty.
     */
    private void seedDemoUserAndBookings() {
        String demoEmail = "demo@travelbuddy.local";
        Integer existing = jdbc.queryForObject(
            "SELECT COUNT(*) FROM users WHERE LOWER(email) = LOWER(?)", Integer.class, demoEmail
        );
        if (existing == null || existing == 0) {
            String hash = new BCryptPasswordEncoder().encode("demo1234");
            jdbc.update(
                "INSERT INTO users (name, email, password, role) VALUES (?, ?, ?, 'USER')",
                "Demo Traveler", demoEmail, hash
            );
            log.info("Seeded demo traveler {}", demoEmail);
        }
        Integer demoId = jdbc.queryForObject(
            "SELECT user_id FROM users WHERE LOWER(email) = LOWER(?)", Integer.class, demoEmail
        );
        if (demoId == null) return;

        Integer hotelBookings = jdbc.queryForObject(
            "SELECT COUNT(*) FROM hotel_bookings WHERE user_id = ?", Integer.class, demoId
        );
        if (hotelBookings == null || hotelBookings == 0) {
            List<Map<String, Object>> hotel = jdbc.queryForList(
                "SELECT hotel_id, price_per_night FROM hotels ORDER BY hotel_id LIMIT 1"
            );
            if (!hotel.isEmpty()) {
                int hotelId = ((Number) hotel.get(0).get("hotel_id")).intValue();
                double price = ((Number) hotel.get(0).get("price_per_night")).doubleValue();
                LocalDate checkIn = LocalDate.now().plusDays(10);
                LocalDate checkOut = checkIn.plusDays(3);
                jdbc.update(
                    """
                    INSERT INTO hotel_bookings (user_id, hotel_id, check_in, check_out, guests, rooms, total_price, status, payment_method, payment_reference)
                    VALUES (?, ?, ?, ?, 2, 1, ?, 'confirmed', 'UPI', 'DEMO-UPI-1001')
                    """,
                    demoId, hotelId, checkIn.toString(), checkOut.toString(), price * 3
                );
            }
        }

        Integer ticketBookings = jdbc.queryForObject(
            "SELECT COUNT(*) FROM ticket_bookings WHERE user_id = ?", Integer.class, demoId
        );
        if (ticketBookings == null || ticketBookings == 0) {
            List<Map<String, Object>> ticket = jdbc.queryForList(
                "SELECT ticket_id, ticket_price FROM attraction_tickets ORDER BY ticket_id LIMIT 1"
            );
            if (!ticket.isEmpty()) {
                int ticketId = ((Number) ticket.get(0).get("ticket_id")).intValue();
                double price = ((Number) ticket.get(0).get("ticket_price")).doubleValue();
                LocalDate visit = LocalDate.now().plusDays(12);
                jdbc.update(
                    """
                    INSERT INTO ticket_bookings (user_id, ticket_id, visit_date, quantity, total_price, status, payment_method, payment_reference)
                    VALUES (?, ?, ?, 2, ?, 'confirmed', 'UPI', 'DEMO-UPI-1002')
                    """,
                    demoId, ticketId, visit.toString(), price * 2
                );
            }
        }
    }

    private static String str(Object val) {
        return val == null ? "" : String.valueOf(val);
    }

    private static double num(Object val, double fallback) {
        return val instanceof Number n ? n.doubleValue() : fallback;
    }

    private static Double nullableNum(Object val) {
        return val instanceof Number n ? n.doubleValue() : null;
    }

    private static int intVal(Object val, int fallback) {
        return val instanceof Number n ? n.intValue() : fallback;
    }
}
