package com.studyield.backend.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.studyield.backend.dto.ProblemSolverDtos.SolveProblemRequest;
import com.studyield.backend.entity.ProblemSolvingSession;
import com.studyield.backend.security.JwtTokenProvider;
import com.studyield.backend.service.ProblemSolverService;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping("/problem-solver")
@CrossOrigin
@SuppressWarnings("null")
public class ProblemSolverController {

    private static final Logger log = LoggerFactory.getLogger(ProblemSolverController.class);
    /**
     * SSE events must be single-line `data: {...}` — the app-wide mapper has
     * indent-output enabled, which would pretty-print payloads across lines
     * and break the frontend's line-based SSE parser.
     */
    private static final ObjectMapper COMPACT_MAPPER = new ObjectMapper();

    private final ProblemSolverService problemSolverService;
    private final JwtTokenProvider tokenProvider;
    private final ObjectMapper objectMapper;

    public ProblemSolverController(ProblemSolverService problemSolverService, JwtTokenProvider tokenProvider, ObjectMapper objectMapper) {
        this.problemSolverService = problemSolverService;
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
    public ResponseEntity<List<ProblemSolvingSession>> listSessions(@RequestHeader("Authorization") @NonNull String token) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(problemSolverService.getUserSessions(userId));
    }

    @PostMapping("/batch/extract")
    public List<String> batchExtract(@RequestBody Map<String,String> body) {
        String text = body.getOrDefault("text","").strip();
        if (text.isEmpty() || text.length() > 100000) throw new IllegalArgumentException("Invalid problem list");
        var parts = text.split("(?m)^\\h*(?:[Qq](?:uestion)?\\h*)?\\d+[.):]\\h+");
        if (parts.length == 1) parts = text.split("\\R+|(?<=\\?)\\h+");
        return java.util.Arrays.stream(parts).map(String::strip).filter(s->!s.isEmpty()).toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProblemSolvingSession> getSession(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(problemSolverService.getSession(id));
    }

    @PostMapping
    public ResponseEntity<ProblemSolvingSession> solveProblem(@RequestHeader("Authorization") @NonNull String token, @RequestBody @NonNull SolveProblemRequest req) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(problemSolverService.solveProblem(userId, req));
    }

    @PostMapping("/{id}/solve")
    public ResponseEntity<ProblemSolvingSession> solveExisting(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(problemSolverService.getSession(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSession(@PathVariable @NonNull UUID id) {
        problemSolverService.deleteSession(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/hint")
    public ResponseEntity<java.util.Map<String, Object>> getHint(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(problemSolverService.nextHint(id));
    }

    @org.springframework.transaction.annotation.Transactional
    @PostMapping("/{id}/hint/reset")
    public ResponseEntity<java.util.Map<String, String>> resetHints(@PathVariable @NonNull UUID id) {
        problemSolverService.getSession(id).hintCount = 0;
        return ResponseEntity.ok(java.util.Map.of("status", "reset"));
    }

    @org.springframework.transaction.annotation.Transactional
    @PostMapping("/{id}/chat")
    public ResponseEntity<java.util.Map<String, Object>> chat(@PathVariable @NonNull UUID id, @RequestBody java.util.Map<String, String> body) {
        String message = body != null ? body.getOrDefault("message", "") : "";
        if (message.isBlank() || message.length()>4000) throw new IllegalArgumentException("Invalid message");
        var session = problemSolverService.getSession(id);
        var history = problemSolverService.saved(session.messagesJson);
        history.add(Map.of("id",UUID.randomUUID().toString(),"role","student","message",message,"createdAt",java.time.LocalDateTime.now().toString()));
        String reply = problemSolverService.chatReply(id, message);
        java.util.Map<String, Object> res = new java.util.LinkedHashMap<>();
        res.put("id", UUID.randomUUID().toString());
        res.put("role", "tutor");
        res.put("message", reply);
        res.put("createdAt", java.time.LocalDateTime.now().toString());
        history.add(res);
        session.messagesJson = objectMapper.valueToTree(history).toString();
        return ResponseEntity.ok(res);
    }

    @GetMapping("/{id}/chat/messages")
    public List<Map<String,Object>> getChatMessages(@PathVariable UUID id) {
        return problemSolverService.saved(problemSolverService.getSession(id).messagesJson);
    }

    @GetMapping("/{id}/similar")
    public ResponseEntity<List<java.util.Map<String, Object>>> getSimilarFresh(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(problemSolverService.similarProblems(id));
    }

    @GetMapping("/{id}/alternative-methods")
    public ResponseEntity<List<java.util.Map<String, Object>>> getAlternativeMethods(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(problemSolverService.alternativeMethods(id));
    }

    @PostMapping("/{id}/practice-quiz")
    public ResponseEntity<List<java.util.Map<String, Object>>> generatePracticeQuiz(@PathVariable @NonNull UUID id, @RequestBody(required = false) java.util.Map<String, Object> body) {
        int count = 5;
        if (body != null && body.get("count") instanceof Number n) {
            count = n.intValue();
        }
        return ResponseEntity.ok(problemSolverService.practiceQuiz(id, count));
    }

    @GetMapping("/{id}/practice-quiz")
    public ResponseEntity<List<java.util.Map<String, Object>>> getPracticeQuiz(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(problemSolverService.saved(problemSolverService.getSession(id).practiceJson));
    }

    @PostMapping("/quiz/{questionId}/answer")
    public ResponseEntity<java.util.Map<String, Object>> submitQuizAnswer(@PathVariable @NonNull String questionId, @RequestBody(required = false) java.util.Map<String, String> body) {
        java.util.Map<String, Object> res = new java.util.LinkedHashMap<>();
        return ResponseEntity.ok(problemSolverService.grade(questionId,body == null ? "" : body.get("answer")));
    }

    @PostMapping("/{id}/explain")
    public ResponseEntity<java.util.Map<String, Object>> explain(@PathVariable @NonNull UUID id, @RequestBody(required = false) java.util.Map<String, String> body) {
        String level = body != null ? body.get("level") : null;
        return ResponseEntity.ok(problemSolverService.explainAtLevel(id, level));
    }

    @GetMapping("/{id}/concept-map")
    public ResponseEntity<java.util.Map<String, Object>> getConceptMap(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(problemSolverService.conceptMap(id));
    }

    @GetMapping("/{id}/formula-cards")
    public ResponseEntity<List<java.util.Map<String, Object>>> getFormulaCards(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(problemSolverService.formulaCards(id));
    }

    @GetMapping("/{id}/graph")
    public ResponseEntity<java.util.Map<String, Object>> getGraph(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(problemSolverService.graphData(id));
    }

    @GetMapping("/{id}/narration")
    public ResponseEntity<java.util.Map<String, Object>> getNarration(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(problemSolverService.narration(id));
    }

    @GetMapping("/bookmarks")
    public ResponseEntity<List<java.util.Map<String, Object>>> getBookmarks(@RequestHeader("Authorization") @NonNull String token) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(problemSolverService.listBookmarks(userId));
    }

    @PostMapping("/{id}/bookmark")
    public ResponseEntity<java.util.Map<String, Object>> addBookmark(@RequestHeader("Authorization") @NonNull String token, @PathVariable @NonNull UUID id, @RequestBody(required = false) java.util.Map<String, Object> body) {
        UUID userId = extractUserId(token);
        java.util.List<String> tags = null;
        if (body != null && body.get("tags") instanceof java.util.List<?> list) {
            tags = list.stream().map(Object::toString).toList();
        }
        String notes = body != null && body.get("notes") instanceof String s ? s : null;
        return ResponseEntity.ok(problemSolverService.addBookmark(userId, id, tags, notes));
    }

    @DeleteMapping("/{id}/bookmark")
    public ResponseEntity<Void> removeBookmark(@RequestHeader("Authorization") @NonNull String token, @PathVariable @NonNull UUID id) {
        UUID userId = extractUserId(token);
        problemSolverService.removeBookmark(userId, id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/bookmark/status")
    public ResponseEntity<java.util.Map<String, Object>> bookmarkStatus(@RequestHeader("Authorization") @NonNull String token, @PathVariable @NonNull UUID id) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(java.util.Map.of("isBookmarked", problemSolverService.isBookmarked(userId, id)));
    }

    /**
     * SSE stream of the staged solution (analysis -&gt; solving -&gt; verification).
     * Events look like `data: {"stage": "...", "type": "start|chunk|result", "data": ...}`.
     * POST is used by the app store (Authorization header); GET exists for
     * EventSource clients, which can pass the JWT as a `token` query param.
     */
    @PostMapping(value = "/{id}/solve/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public void solveStreamPost(@PathVariable @NonNull UUID id,
                                @RequestHeader(value = "Authorization", required = false) String token,
                                HttpServletResponse response) throws IOException {
        extractUserId(token);
        streamSolution(id, response);
    }

    @GetMapping(value = "/{id}/solve/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public void solveStreamGet(@PathVariable @NonNull UUID id,
                               @RequestHeader(value = "Authorization", required = false) String token,
                               @RequestParam(value = "token", required = false) String tokenParam,
                               HttpServletResponse response) throws IOException {
        String effective = token != null ? token : (tokenParam != null ? "Bearer " + tokenParam : null);
        extractUserId(effective);
        streamSolution(id, response);
    }

    private void streamSolution(@NonNull UUID id, HttpServletResponse response) throws IOException {
        ProblemSolvingSession session = problemSolverService.getSession(id);

        response.setContentType(MediaType.TEXT_EVENT_STREAM_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-cache");
        response.setHeader("X-Accel-Buffering", "no");
        PrintWriter writer = response.getWriter();

        List<Map<String, String>> steps = new ArrayList<>();
        String finalAnswer = "";
        try {
            JsonNode root = objectMapper.readTree(session.getSolutionOutputJson() != null ? session.getSolutionOutputJson() : "{}");
            JsonNode stepsNode = root.path("steps");
            if (stepsNode.isArray()) {
                for (JsonNode s : stepsNode) {
                    Map<String, String> step = new LinkedHashMap<>();
                    step.put("title", s.path("title").asText("Step"));
                    step.put("explanation", s.path("explanation").asText(""));
                    steps.add(step);
                }
            }
            finalAnswer = root.path("finalAnswer").asText("");
        } catch (Exception ex) {
            log.warn("Could not parse stored solution for streaming: {}", ex.toString());
        }

        try {
            sendStage(writer, "analysis", "start", null);
            sendStage(writer, "analysis", "chunk",
                    "Analyzing this " + session.getSubject() + " problem: " + truncate(session.getProblemInput(), 300));
            Map<String, Object> analysisResult = new LinkedHashMap<>();
            analysisResult.put("summary", "Identified a " + session.getSubject() + " problem with " + steps.size() + " solution steps.");
            sendStage(writer, "analysis", "result", analysisResult);

            sendStage(writer, "solving", "start", null);
            for (Map<String, String> step : steps) {
                sendStage(writer, "solving", "chunk", step.get("title") + ": " + step.get("explanation"));
                sleepQuietly(150);
            }
            Map<String, Object> solvingResult = new LinkedHashMap<>();
            solvingResult.put("steps", steps);
            sendStage(writer, "solving", "result", solvingResult);

            sendStage(writer, "verification", "start", null);
            String verification = finalAnswer.isBlank()
                    ? "Review the generated steps against the problem statement."
                    : "Generated final answer (not independently verified): " + finalAnswer;
            sendStage(writer, "verification", "chunk", verification);
            Map<String, Object> verificationResult = new LinkedHashMap<>();
            verificationResult.put("finalAnswer", finalAnswer);
            verificationResult.put("verified", false);
            sendStage(writer, "verification", "result", verificationResult);

            Map<String, Object> complete = new LinkedHashMap<>();
            complete.put("steps", steps);
            complete.put("finalAnswer", finalAnswer);
            sendStage(writer, "complete", "result", complete);
            writer.flush();
        } catch (IOException ex) {
            log.debug("Solve SSE client disconnected: {}", ex.toString());
        }
    }

    private void sendStage(PrintWriter writer, String stage, String type, Object data) throws IOException {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("stage", stage);
        event.put("type", type);
        event.put("data", data);
        try {
            writer.write("data: " + COMPACT_MAPPER.writeValueAsString(event) + "\n\n");
        } catch (Exception ex) {
            throw new IOException("Failed to serialize SSE payload", ex);
        }
        writer.flush();
        if (writer.checkError()) {
            throw new IOException("SSE client disconnected");
        }
    }

    private static String truncate(String s, int max) {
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
