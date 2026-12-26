package com.travelbuddy.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of(
            "error", ex.getMessage() != null ? ex.getMessage() : "Bad request",
            "timestamp", Instant.now().toString()
        ));
    }

    /**
     * Missing pages and files get a 404. Browser pages get a friendly HTML page;
     * API paths get a small JSON body.
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<?> handleNotFound(NoResourceFoundException ex, HttpServletRequest request) {
        String path = request.getRequestURI();
        boolean isApi = path.startsWith("/api/") || path.startsWith("/actuator")
            || path.startsWith("/v3/api-docs") || path.startsWith("/swagger");

        if (isApi) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                "error", "Not found",
                "path", path,
                "timestamp", Instant.now().toString()
            ));
        }

        String accept = request.getHeader("Accept");
        boolean wantsHtml = accept == null || accept.contains("text/html") || accept.contains("*/*");
        if (wantsHtml) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .contentType(new MediaType(MediaType.TEXT_HTML, StandardCharsets.UTF_8))
                .body(notFoundPage());
        }

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
            "error", "Not found",
            "path", path,
            "timestamp", Instant.now().toString()
        ));
    }

    private String notFoundPage() {
        try {
            ClassPathResource page = new ClassPathResource("static/404.html");
            if (page.exists()) {
                return new String(page.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            }
        } catch (IOException ignored) {
            // Fall through to the plain page below
        }
        return "<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"UTF-8\"><title>Page not found - TravelBuddy AI</title></head>"
            + "<body style=\"font-family:sans-serif;background:#0f172a;color:#f8fafc;text-align:center;padding:3rem 1rem\">"
            + "<h1>Page not found</h1><p>This page is not available.</p>"
            + "<p><a style=\"color:#a5b4fc\" href=\"/\">Back to TravelBuddy AI home</a></p></body></html>";
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneric(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
            "error", "An unexpected server error occurred",
            "detail", ex.getClass().getSimpleName(),
            "timestamp", Instant.now().toString()
        ));
    }
}
