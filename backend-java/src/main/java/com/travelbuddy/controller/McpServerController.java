package com.travelbuddy.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.travelbuddy.service.TravelAgentTools;
import com.travelbuddy.service.TravelRagService;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Standards-compliant MCP (Model Context Protocol) JSON-RPC 2.0 server endpoint
 * plus REST inspection endpoints for RAG search and Agent tools.
 */
@RestController
public class McpServerController {

    private final TravelAgentTools agentTools;
    private final TravelRagService ragService;
    private final ObjectMapper objectMapper;

    public McpServerController(TravelAgentTools agentTools, TravelRagService ragService, ObjectMapper objectMapper) {
        this.agentTools = agentTools;
        this.ragService = ragService;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/mcp/info")
    public Map<String, Object> mcpInfo() {
        return Map.of(
            "protocol", "MCP (Model Context Protocol)",
            "protocolVersion", "2024-11-05",
            "serverName", "travelbuddy-mcp-server",
            "serverVersion", "1.0.0",
            "endpoint", "POST /mcp",
            "tools", agentTools.listToolSchemas()
        );
    }

    @PostMapping("/mcp")
    @SuppressWarnings("unchecked")
    public Map<String, Object> handleJsonRpc(@RequestBody Map<String, Object> request) {
        Object id = request.get("id");
        String method = request.get("method") != null ? String.valueOf(request.get("method")) : "";
        Map<String, Object> params = request.get("params") instanceof Map<?, ?> m
            ? (Map<String, Object>) m
            : Map.of();

        try {
            Object result = switch (method) {
                case "initialize" -> Map.of(
                    "protocolVersion", "2024-11-05",
                    "serverInfo", Map.of("name", "travelbuddy-mcp-server", "version", "1.0.0"),
                    "capabilities", Map.of(
                        "tools", Map.of("listChanged", false),
                        "resources", Map.of("listChanged", false)
                    )
                );
                case "ping" -> Map.of();
                case "tools/list" -> Map.of("tools", agentTools.listToolSchemas());
                case "tools/call" -> {
                    String toolName = String.valueOf(params.getOrDefault("name", ""));
                    Map<String, Object> args = params.get("arguments") instanceof Map<?, ?> am
                        ? (Map<String, Object>) am
                        : Map.of();
                    Object output = agentTools.invokeTool(toolName, args);
                    String text = objectMapper.writeValueAsString(output);
                    yield Map.of(
                        "content", List.of(Map.of("type", "text", "text", text)),
                        "isError", false
                    );
                }
                case "resources/list" -> Map.of(
                    "resources", List.of(
                        Map.of(
                            "uri", "travelbuddy://rag/stats",
                            "name", "RAG Index Stats",
                            "mimeType", "application/json"
                        )
                    )
                );
                case "resources/read" -> {
                    String uri = String.valueOf(params.getOrDefault("uri", ""));
                    if ("travelbuddy://rag/stats".equals(uri)) {
                        yield Map.of(
                            "contents", List.of(Map.of(
                                "uri", uri,
                                "mimeType", "application/json",
                                "text", objectMapper.writeValueAsString(ragService.indexStats())
                            ))
                        );
                    }
                    throw new IllegalArgumentException("Unknown resource URI: " + uri);
                }
                default -> throw new IllegalArgumentException("Unsupported MCP method: " + method);
            };
            return jsonRpcSuccess(id, result);
        } catch (Exception e) {
            return jsonRpcError(id, -32602, e.getMessage());
        }
    }

    @GetMapping("/api/rag/stats")
    public Map<String, Object> ragStats() {
        return ragService.indexStats();
    }

    @GetMapping("/api/rag/search")
    public List<Map<String, Object>> ragSearch(
            @RequestParam String q,
            @RequestParam(defaultValue = "4") int topK) {
        return ragService.retrieve(q, topK).stream().map(hit -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", hit.document().id());
            row.put("title", hit.document().title());
            row.put("source", hit.document().source());
            row.put("score", hit.score());
            row.put("metadata", hit.document().metadata());
            return row;
        }).toList();
    }

    @GetMapping("/api/agent/tools")
    public List<Map<String, Object>> listAgentTools() {
        return agentTools.listToolSchemas();
    }

    @PostMapping("/api/agent/tools/{toolName}")
    public Map<String, Object> runAgentTool(
            @PathVariable String toolName,
            @RequestBody(required = false) Map<String, Object> args) {
        return agentTools.invokeTool(toolName, args);
    }

    private static Map<String, Object> jsonRpcSuccess(Object id, Object result) {
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("jsonrpc", "2.0");
        resp.put("id", id);
        resp.put("result", result);
        return resp;
    }

    private static Map<String, Object> jsonRpcError(Object id, int code, String message) {
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("jsonrpc", "2.0");
        resp.put("id", id);
        resp.put("error", Map.of("code", code, "message", message != null ? message : "Error"));
        return resp;
    }
}
