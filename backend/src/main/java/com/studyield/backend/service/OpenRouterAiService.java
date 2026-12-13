package com.studyield.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Central AI gateway for Learnyx.
 *
 * <p>Primary provider is Groq (OpenAI-compatible chat completions at
 * https://api.groq.com/openai/v1), with OpenRouter
 * (https://openrouter.ai/api/v1) as automatic fallback when its key is set.
 *
 * <p>All AI features (flashcards, quizzes, problem solving, research synthesis,
 * teach-back evaluation, learning paths, summaries, chat, slides) go through
 * this service. Configure with the GROQ_API_KEY environment variable
 * (and optionally OPENROUTER_API_KEY as fallback).</p>
 *
 * <p>If no provider key is configured (or all calls fail), every method returns
 * {@code null} so callers can fall back to deterministic stub content and the
 * app keeps working offline.</p>
 */
@Service
public class OpenRouterAiService {

    private static final Logger log = LoggerFactory.getLogger(OpenRouterAiService.class);
    private static final String GROQ_URL = "https://api.groq.com/openai/v1/chat/completions";
    private static final String OPENROUTER_URL = "https://openrouter.ai/api/v1/chat/completions";

    private final String groqApiKey;
    private final String groqModel;
    private final String openRouterApiKey;
    private final String openRouterModel;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public OpenRouterAiService(
            @Value("${groq.api-key:}") String groqApiKey,
            @Value("${groq.model:openai/gpt-oss-120b}") String groqModel,
            @Value("${openrouter.api.key:}") String openRouterApiKey,
            @Value("${openrouter.api.model:openrouter/free}") String openRouterModel,
            ObjectMapper objectMapper) {
        this.groqApiKey = groqApiKey == null ? "" : groqApiKey.trim();
        this.groqModel = (groqModel == null || groqModel.isBlank()) ? "openai/gpt-oss-120b" : groqModel.trim();
        this.openRouterApiKey = openRouterApiKey == null ? "" : openRouterApiKey.trim();
        this.openRouterModel = (openRouterModel == null || openRouterModel.isBlank()) ? "openrouter/free" : openRouterModel.trim();
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
        if (!this.groqApiKey.isEmpty()) {
            log.info("AI gateway ready: Groq primary (model={}){}", this.groqModel,
                    this.openRouterApiKey.isEmpty() ? "" : ", OpenRouter fallback configured");
        } else if (!this.openRouterApiKey.isEmpty()) {
            log.info("AI gateway ready: OpenRouter only (model={}). Set GROQ_API_KEY for faster Groq inference.", this.openRouterModel);
        } else {
            log.warn("AI gateway has NO provider key. Set GROQ_API_KEY (or OPENROUTER_API_KEY); AI features will use stub fallbacks until then.");
        }
    }

    public boolean isConfigured() {
        return !groqApiKey.isEmpty() || !openRouterApiKey.isEmpty();
    }

    /** Which provider would serve the next request: groq, openrouter, or none. */
    public String activeProvider() {
        if (!groqApiKey.isEmpty()) {
            return "groq";
        }
        if (!openRouterApiKey.isEmpty()) {
            return "openrouter";
        }
        return "none";
    }

    /**
     * Plain chat completion. Returns the assistant message content, or null on any failure.
     */
    public String chat(String systemPrompt, String userPrompt) {
        return chat(systemPrompt, userPrompt, 0.7, 2000);
    }

    public String chat(String systemPrompt, String userPrompt, double temperature, int maxTokens) {
        return generate(systemPrompt, userPrompt, temperature, maxTokens, false);
    }

    /**
     * Chat completion expected to contain JSON (enforced via response_format
     * when the model supports it, otherwise extracted from fences).
     * Returns the JSON text, or null on any failure.
     */
    public String chatJson(String systemPrompt, String userPrompt) {
        return chatJson(systemPrompt, userPrompt, 0.5, 3000);
    }

    public String chatJson(String systemPrompt, String userPrompt, double temperature, int maxTokens) {
        String content = generate(systemPrompt + " Always respond with valid JSON only, no markdown fences, no commentary.",
                userPrompt, temperature, maxTokens, true);
        if (content == null) {
            return null;
        }
        return extractJson(content);
    }

    private String generate(String systemPrompt, String userPrompt, double temperature, int maxTokens, boolean jsonMode) {
        org.springframework.web.server.ResponseStatusException failure = null;
        if (!groqApiKey.isEmpty()) {
            try {
                String result = callProvider("groq", GROQ_URL, groqApiKey, groqModel,
                        systemPrompt, userPrompt, temperature, maxTokens, jsonMode, false);
                if (result != null) return result;
            } catch (org.springframework.web.server.ResponseStatusException error) {
                failure = error;
            }
        }
        if (!openRouterApiKey.isEmpty()) {
            try {
                String result = callProvider("openrouter", OPENROUTER_URL, openRouterApiKey, openRouterModel,
                        systemPrompt, userPrompt, temperature, maxTokens, jsonMode, true);
                if (result != null) return result;
            } catch (org.springframework.web.server.ResponseStatusException error) {
                failure = error;
            }
        }
        if (isConfigured()) {
            if (failure != null) throw failure;
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                    "The AI provider is unavailable. Check its key and quota, then try again.");
        }
        return null;
    }

    /** One provider call with a single retry on transient failures. */
    private String callProvider(String name, String url, String key, String model,
                                String systemPrompt, String userPrompt,
                                double temperature, int maxTokens, boolean jsonMode,
                                boolean isFallback) {
        Exception lastFailure = null;
        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                Map<String, Object> payload = new HashMap<>();
                payload.put("model", model);
                List<Map<String, String>> messages = new ArrayList<>();
                messages.add(Map.of("role", "system", "content", systemPrompt == null ? "" : systemPrompt));
                messages.add(Map.of("role", "user", "content", userPrompt == null ? "" : userPrompt));
                payload.put("messages", messages);
                payload.put("temperature", temperature);
                payload.put("max_tokens", maxTokens);
                if (jsonMode) {
                    payload.put("response_format", Map.of("type", "json_object"));
                }

                String body = objectMapper.writeValueAsString(payload);
                HttpRequest.Builder builder = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .timeout(Duration.ofSeconds(60))
                        .header("Content-Type", "application/json")
                        .header("Authorization", "Bearer " + key)
                        .POST(HttpRequest.BodyPublishers.ofString(body));
                if ("openrouter".equals(name)) {
                    builder.header("HTTP-Referer", "http://localhost:5189")
                            .header("X-Title", "Learnyx");
                }
                HttpRequest request = builder.build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() != 200) {
                    log.warn("{} API returned status {} (attempt {}/2)", name, response.statusCode(), attempt);
                    if (jsonMode && response.statusCode() == 400 && attempt == 1
                            && response.body().contains("json_validate_failed")) {
                        temperature = 0;
                        continue;
                    }
                    if ((response.statusCode() == 401 || response.statusCode() == 403) && !isFallback) {
                        return null;
                    }
                    if ((response.statusCode() >= 500 || response.statusCode() == 429) && attempt == 1) {
                        long delay = 2000;
                        if (response.statusCode()==429 && response.headers()!=null) {
                            String seconds = response.headers().firstValue("Retry-After").orElse("");
                            if (seconds.matches("[0-9]{1,3}")) delay = Math.clamp(Long.parseLong(seconds),2L,30L)*1000;
                        }
                        sleepQuietly(delay);
                        continue;
                    }
                    if (response.statusCode() == 429) {
                        throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.TOO_MANY_REQUESTS,
                                "AI quota reached. Please try again after the provider limit resets.");
                    }
                    return null;
                }
                JsonNode root = objectMapper.readTree(response.body());
                String content = extractAssistantContent(root);
                if (content == null || content.isBlank()) {
                    String error = root.path("error").path("message").asText("");
                    log.warn("{} API returned no content (attempt {}/2): {}", name, attempt, truncate(error.isEmpty() ? response.body() : error, 300));
                    return null;
                }
                return content.trim();
            } catch (org.springframework.web.server.ResponseStatusException error) {
                throw error;
            } catch (Exception ex) {
                lastFailure = ex;
                log.warn("{} API call failed (attempt {}/2): {}", name, attempt, ex.toString());
                if (attempt == 1) {
                    sleepQuietly(1000);
                }
            }
        }
        log.warn("{} API call failed after retries: {}", name, lastFailure);
        return null;
    }

    /** Extracts assistant text, tolerating reasoning-style array content payloads. */
    private static String extractAssistantContent(JsonNode root) {
        JsonNode choices = root.path("choices");
        if (!choices.isArray() || choices.isEmpty()) {
            return null;
        }
        JsonNode message = choices.get(0).path("message");
        JsonNode content = message.path("content");
        if (content.isTextual()) {
            String text = content.asText(null);
            if (text != null && !text.isBlank()) {
                return text;
            }
        } else if (content.isArray()) {
            StringBuilder sb = new StringBuilder();
            for (JsonNode part : content) {
                if (part.isTextual()) {
                    sb.append(part.asText());
                } else if (part.isObject()) {
                    JsonNode text = part.path("text");
                    if (text.isTextual()) {
                        sb.append(text.asText());
                    }
                }
            }
            if (!sb.toString().isBlank()) {
                return sb.toString();
            }
        }
        JsonNode reasoning = message.path("reasoning");
        if (reasoning.isTextual() && !reasoning.asText("").isBlank()) {
            return reasoning.asText();
        }
        return null;
    }

    /**
     * Normalizes a parsed AI response into a JSON array.
     *
     * <p>With {@code response_format: json_object} the model often wraps arrays
     * ({@code {"questions": [...]}}) or returns a single item object
     * ({@code {"question": ...}}). This unwraps common wrappers and wraps lone
     * item objects, so callers always get an array (or null).</p>
     */
    public JsonNode asArray(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        if (node.isArray()) {
            return node;
        }
        if (node.isObject()) {
            if (node.path("question").isTextual() && node.path("options").isArray()) {
                return objectMapper.createArrayNode().add(node);
            }
            for (String key : new String[]{"questions", "question", "flashcards", "flashcard", "cards",
                    "quizzes", "quiz", "exam", "items", "data", "results",
                    "steps", "modules", "module", "milestones", "milestone", "methods", "method",
                    "problems", "problem", "formulas", "formula", "hints", "options"}) {
                JsonNode child = node.path(key);
                if (child.isArray() && !child.isEmpty()) {
                    return child;
                }
            }
            java.util.Iterator<java.util.Map.Entry<String, JsonNode>> fields = node.fields();
            while (fields.hasNext()) {
                JsonNode child = fields.next().getValue();
                if (child.isArray() && !child.isEmpty()) {
                    return child;
                }
            }
            if (node.has("question") || node.has("front") || node.has("problem")
                    || node.has("title") || node.has("methodName") || node.has("options")
                    || node.has("back") || node.has("explanation") || node.has("methodDescription")) {
                return objectMapper.createArrayNode().add(node);
            }
        }
        return null;
    }

    /**
     * Parse JSON text into a JsonNode, or return null if invalid.
     */
    public JsonNode parseJson(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readTree(json);
        } catch (Exception ex) {
            return null;
        }
    }

    /** Strip markdown code fences and extract the first JSON object/array. */
    public static String extractJson(String text) {
        if (text == null) {
            return null;
        }
        String t = text.trim();
        if (t.startsWith("```")) {
            int firstNewline = t.indexOf('\n');
            int lastFence = t.lastIndexOf("```");
            if (firstNewline >= 0 && lastFence > firstNewline) {
                t = t.substring(firstNewline + 1, lastFence).trim();
            } else {
                t = t.replaceAll("^```[a-zA-Z]*", "").replaceAll("```$", "").trim();
            }
        }
        int objStart = t.indexOf('{');
        int arrStart = t.indexOf('[');
        int start;
        if (objStart >= 0 && arrStart >= 0) {
            start = Math.min(objStart, arrStart);
        } else {
            start = Math.max(objStart, arrStart);
        }
        if (start < 0) {
            return null;
        }
        char open = t.charAt(start);
        char close = open == '{' ? '}' : ']';
        int end = t.lastIndexOf(close);
        if (end <= start) {
            return null;
        }
        return t.substring(start, end + 1);
    }

    public static String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }

    private static void sleepQuietly(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}
