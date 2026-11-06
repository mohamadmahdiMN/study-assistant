package com.studyield.backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.studyield.backend.entity.ChatConversation;
import com.studyield.backend.entity.ChatMessage;
import com.studyield.backend.security.JwtTokenProvider;
import com.studyield.backend.service.ChatService;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping("/chat/conversations")
@CrossOrigin
@SuppressWarnings("null")
public class ChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);

    private final ChatService chatService;
    private final JwtTokenProvider tokenProvider;
    private final ObjectMapper objectMapper;
    /**
     * SSE events must be single-line `data: {...}` — the app-wide mapper has
     * indent-output enabled, which would pretty-print payloads across lines
     * and break the frontend's line-based SSE parser.
     */
    private static final ObjectMapper COMPACT_MAPPER = new ObjectMapper();

    public ChatController(ChatService chatService, JwtTokenProvider tokenProvider, ObjectMapper objectMapper) {
        this.chatService = chatService;
        this.tokenProvider = tokenProvider;
        this.objectMapper = objectMapper;
    }

    @NonNull
    private UUID extractUserId(String bearerToken) {
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return Objects.requireNonNull(tokenProvider.getUserIdFromJWT(bearerToken.substring(7)));
        }
        throw new IllegalArgumentException("Unauthorized");
    }

    @GetMapping
    public ResponseEntity<List<ChatConversation>> listConversations(@RequestHeader("Authorization") @NonNull String token) {
        return ResponseEntity.ok(chatService.listConversations(extractUserId(token)));
    }

    @PostMapping
    public ResponseEntity<ChatConversation> createConversation(@RequestHeader("Authorization") @NonNull String token,
                                                              @RequestBody(required = false) Map<String, Object> body) {
        UUID userId = extractUserId(token);
        String title = null;
        List<String> kbIds = null;
        if (body != null) {
            Object t = body.get("title");
            if (t instanceof String s && !s.isBlank()) {
                title = s;
            }
            Object k = body.get("knowledgeBaseIds");
            if (k instanceof List<?> list) {
                kbIds = list.stream().map(Object::toString).toList();
            }
        }
        return ResponseEntity.ok(chatService.createConversation(userId, title, kbIds));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ChatConversation> getConversation(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(chatService.getConversation(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ChatConversation> updateConversation(@PathVariable @NonNull UUID id,
                                                               @RequestBody Map<String, Object> body) {
        Object t = body != null ? body.get("title") : null;
        return ResponseEntity.ok(chatService.updateConversation(id, t instanceof String s ? s : null));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteConversation(@PathVariable @NonNull UUID id) {
        chatService.deleteConversation(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/messages")
    public ResponseEntity<List<ChatMessage>> getMessages(@PathVariable("id") @NonNull UUID conversationId) {
        return ResponseEntity.ok(chatService.getMessages(conversationId));
    }

    @PostMapping("/{id}/messages")
    public ResponseEntity<ChatMessage> sendMessage(@PathVariable("id") @NonNull UUID conversationId,
                                                   @RequestBody Map<String, String> body) {
        String content = body != null ? body.get("content") : null;
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("Message content is required");
        }
        chatService.saveUserMessage(conversationId, content);
        return ResponseEntity.ok(chatService.generateReply(conversationId));
    }

    /**
     * SSE stream for chat replies. Writes `data: {...}` events (with a space,
     * matching the frontend parser), then `data: [DONE]`.
     */
    @PostMapping(value = "/{id}/messages/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public void sendMessageStream(@PathVariable("id") @NonNull UUID conversationId,
                                  @RequestBody Map<String, String> body,
                                  HttpServletResponse response) throws IOException {
        String content = body != null ? body.get("content") : null;
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("Message content is required");
        }

        response.setContentType(MediaType.TEXT_EVENT_STREAM_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-cache");
        response.setHeader("X-Accel-Buffering", "no");
        PrintWriter writer = response.getWriter();

        try {
            // Heartbeat first so the client sees an open stream while AI generates.
            writer.write(": connected\n\n");
            writer.flush();

            chatService.saveUserMessage(conversationId, content);
            ChatMessage reply = chatService.generateReply(conversationId);

            streamTextInChunks(writer, reply.getContent());
            sendEvent(writer, Map.of("type", "done", "data", "done"));
            writer.write("data: [DONE]\n\n");
            writer.flush();
        } catch (IOException ex) {
            log.debug("Chat SSE client disconnected: {}", ex.toString());
        } catch (Exception ex) {
            log.warn("Chat stream failed: {}", ex.toString());
            try {
                Map<String, Object> errorChunk = new LinkedHashMap<>();
                errorChunk.put("type", "content");
                errorChunk.put("data", "Sorry, the AI request failed. Please try again.");
                sendEvent(writer, errorChunk);
                sendEvent(writer, Map.of("type", "done", "data", "done"));
                writer.write("data: [DONE]\n\n");
                writer.flush();
            } catch (IOException ignored) {
                // client already gone
            }
        }
    }

    private void streamTextInChunks(PrintWriter writer, String text) throws IOException {
        if (text == null || text.isEmpty()) {
            sendEvent(writer, Map.of("type", "content", "data", ""));
            return;
        }
        int chunkSize = 600;
        for (int i = 0; i < text.length(); i += chunkSize) {
            String piece = text.substring(i, Math.min(i + chunkSize, text.length()));
            Map<String, Object> chunk = new LinkedHashMap<>();
            chunk.put("type", "content");
            chunk.put("data", piece);
            sendEvent(writer, chunk);
            try {
                Thread.sleep(120);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    private void sendEvent(PrintWriter writer, Map<String, Object> payload) throws IOException {
        try {
            writer.write("data: " + COMPACT_MAPPER.writeValueAsString(payload) + "\n\n");
        } catch (Exception ex) {
            throw new IOException("Failed to serialize SSE payload", ex);
        }
        writer.flush();
        if (writer.checkError()) {
            throw new IOException("SSE client disconnected");
        }
    }
}
