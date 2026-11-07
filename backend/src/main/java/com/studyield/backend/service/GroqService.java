package com.studyield.backend.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.util.LinkedMultiValueMap;
import java.io.IOException;
import java.util.Base64;

import java.util.List;
import java.util.Map;

@Service
public class GroqService {

    private static final Logger log = LoggerFactory.getLogger(GroqService.class);

    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String model;
    private final RestClient restClient;

    public GroqService(
            ObjectMapper objectMapper,
            @Value("${groq.api-key:}") String apiKey,
            @Value("${groq.model:openai/gpt-oss-120b}") String model) {
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.model = model;
        this.restClient = RestClient.builder()
                .baseUrl("https://api.groq.com/openai/v1")
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    public String complete(String systemPrompt, String userPrompt) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "AI is not configured. Set GROQ_API_KEY and restart the backend.");
        }

        Map<String, Object> request = Map.of(
                "model", model,
                "temperature", 0.3,
                "max_tokens", 2048,
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)
                )
        );

        try {
            Map<String, Object> response = restClient.post()
                    .uri("/chat/completions")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                    .body(request)
                    .retrieve()
                    .body(new org.springframework.core.ParameterizedTypeReference<>() {});
            return extractContent(response);
        } catch (ResponseStatusException exception) {
            throw exception;
        } catch (HttpClientErrorException exception) {
            String body = "";
            try {
                body = exception.getResponseBodyAsString();
            } catch (Exception ignored) {
                // keep raw body empty
            }
            log.warn("Groq API error {}: {}", exception.getStatusCode(), body.length() > 300 ? body.substring(0, 300) : body);
            if (exception.getStatusCode().value() == 401 || exception.getStatusCode().value() == 403) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "AI key was rejected by Groq. Check GROQ_API_KEY and restart the backend.");
            }
            if (exception.getStatusCode().value() == 404) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "The configured Groq model '" + model + "' is not available. Set GROQ_MODEL=openai/gpt-oss-120b and restart.");
            }
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "The AI service could not complete this request. Please try again.");
        } catch (Exception exception) {
            log.warn("Groq call failed: {}", exception.toString());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "The AI service could not complete this request. Please try again.");
        }
    }

    public String extractImage(MultipartFile file) {
        requireConfigured();
        if (file == null || file.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Upload an image first");
        String type = file.getContentType();
        if (!List.of("image/png", "image/jpeg", "image/webp").contains(type)) {
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Use a PNG, JPEG, or WebP image");
        }
        if (file.getSize() > 14 * 1024 * 1024) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Image must be smaller than 14 MB");
        try {
            String image = "data:" + type + ";base64," + Base64.getEncoder().encodeToString(file.getBytes());
            Map<String, Object> payload = Map.of("model", "qwen/qwen3.8-27b", "max_tokens", 1500,
                    "messages", List.of(Map.of("role", "user", "content", List.of(
                            Map.of("type", "text", "text", "Transcribe all visible text exactly. Preserve equations and line breaks. Return only the transcription; do not invent unreadable text."),
                            Map.of("type", "image_url", "image_url", Map.of("url", image))))));
            Map<String, Object> response = restClient.post().uri("/chat/completions")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey).body(payload).retrieve()
                    .body(new org.springframework.core.ParameterizedTypeReference<>() {});
            return extractContent(response);
        } catch (IOException error) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Image could not be read");
        }
    }

    public String transcribe(MultipartFile file) {
        requireConfigured();
        if (file == null || file.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Upload audio first");
        if (file.getSize() > 25 * 1024 * 1024) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Audio must be smaller than 25 MB");
        var form = new LinkedMultiValueMap<String, Object>();
        form.add("file", file.getResource());
        form.add("model", "whisper-large-v3-turbo");
        Map<String, Object> response = restClient.post().uri("/audio/transcriptions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .contentType(MediaType.MULTIPART_FORM_DATA).body(form).retrieve()
                .body(new org.springframework.core.ParameterizedTypeReference<>() {});
        if (response == null || !(response.get("text") instanceof String text) || text.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "No intelligible speech was found");
        }
        return text.trim();
    }

    private void requireConfigured() {
        if (apiKey == null || apiKey.isBlank()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Configure GROQ_API_KEY before importing images or audio");
    }

    public List<GeneratedFlashcard> generateFlashcards(String content, int count) {
        String answer = complete(
                "You create accurate, concise study flashcards. Return only a JSON array; do not use Markdown. "
                        + "Every item must have non-empty string properties front, back, and hint.",
                "Create " + count + " flashcards from this study material:\n\n" + content
        );
        try {
            return objectMapper.readValue(extractJsonArray(answer), new TypeReference<>() {});
        } catch (Exception exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "The AI returned an invalid flashcard response. Please try again.");
        }
    }

    private String extractContent(Map<String, Object> response) {
        if (response == null || !(response.get("choices") instanceof List<?> choices) || choices.isEmpty()
                || !(choices.getFirst() instanceof Map<?, ?> choice)
                || !(choice.get("message") instanceof Map<?, ?> message)) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "The AI service returned an empty response. Please try again.");
        }
        Object content = message.get("content");
        if (content instanceof String text && !text.isBlank()) {
            return text.trim();
        }
        // Tolerate reasoning-style array content: [{type, text}, ...]
        if (content instanceof List<?> parts) {
            StringBuilder sb = new StringBuilder();
            for (Object part : parts) {
                if (part instanceof String s) {
                    sb.append(s);
                } else if (part instanceof Map<?, ?> m && m.get("text") instanceof String t) {
                    sb.append(t);
                }
            }
            if (!sb.toString().isBlank()) {
                return sb.toString().trim();
            }
        }
        // Some models put the answer in reasoning when content is empty.
        if (message.get("reasoning") instanceof String reasoning && !reasoning.isBlank()) {
            return reasoning.trim();
        }
        // Last resort: dump structured content to text so callers can still parse JSON.
        try {
            if (content != null) {
                JsonNode node = objectMapper.valueToTree(content);
                if (node.isArray() && !node.isEmpty()) {
                    StringBuilder sb = new StringBuilder();
                    for (JsonNode part : node) {
                        JsonNode text = part.isTextual() ? part : part.path("text");
                        if (text.isTextual()) {
                            sb.append(text.asText());
                        }
                    }
                    if (!sb.toString().isBlank()) {
                        return sb.toString().trim();
                    }
                }
            }
        } catch (Exception ignored) {
            // fall through to the error below
        }
        throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                "The AI service returned an empty response. Please try again.");
    }

    private String extractJsonArray(String text) {
        int start = text.indexOf('[');
        int end = text.lastIndexOf(']');
        if (start < 0 || end <= start) {
            throw new IllegalArgumentException("No JSON array found");
        }
        return text.substring(start, end + 1);
    }

    public record GeneratedFlashcard(String front, String back, String hint) {}
}
