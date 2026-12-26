package com.travelbuddy.controller;

import com.travelbuddy.service.ChatbotService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatbotService chatbotService;
    private final JdbcTemplate jdbc;

    public ChatController(ChatbotService chatbotService, JdbcTemplate jdbc) {
        this.chatbotService = chatbotService;
        this.jdbc = jdbc;
    }

    public record ChatRequest(String message, Integer userId, String preferredLanguage, String activeTopic) {}

    @PostMapping
    public ChatbotService.ChatReply chat(@RequestBody ChatRequest request) {
        String msg = request != null ? request.message() : "";
        Integer userId = request != null ? request.userId() : null;
        String activeTopic = request != null ? request.activeTopic() : null;
        return chatbotService.reply(msg, userId, activeTopic);
    }

    @GetMapping("/history")
    public List<Map<String, Object>> history(@RequestParam(required = false) Integer userId) {
        if (userId != null) {
            return jdbc.queryForList(
                "SELECT chat_id, user_id, user_message, bot_response, timestamp FROM chat_history WHERE user_id = ? ORDER BY chat_id DESC LIMIT 50",
                userId
            );
        }
        return jdbc.queryForList(
            "SELECT chat_id, user_id, user_message, bot_response, timestamp FROM chat_history ORDER BY chat_id DESC LIMIT 50"
        );
    }

    @PostMapping("/clear")
    public Map<String, Object> clear(@RequestParam(required = false) Integer userId) {
        if (userId != null) {
            jdbc.update("DELETE FROM chat_history WHERE user_id = ?", userId);
        } else {
            jdbc.update("DELETE FROM chat_history");
        }
        return Map.of("success", true);
    }
}
