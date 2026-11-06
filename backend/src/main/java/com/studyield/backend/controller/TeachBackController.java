package com.studyield.backend.controller;

import com.studyield.backend.dto.TeachBackDtos.CreateTeachBackRequest;
import com.studyield.backend.dto.TeachBackDtos.SubmitTeachBackRequest;
import com.studyield.backend.entity.TeachBackSession;
import com.studyield.backend.security.JwtTokenProvider;
import com.studyield.backend.service.TeachBackService;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping("/teach-back")
@CrossOrigin
@SuppressWarnings("null")
public class TeachBackController {

    private final TeachBackService teachBackService;
    private final JwtTokenProvider tokenProvider;

    public TeachBackController(TeachBackService teachBackService, JwtTokenProvider tokenProvider) {
        this.teachBackService = teachBackService;
        this.tokenProvider = tokenProvider;
    }

    @NonNull
    private UUID extractUserId(String bearerToken) {
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return Objects.requireNonNull(tokenProvider.getUserIdFromJWT(bearerToken.substring(7)));
        }
        throw new IllegalArgumentException("Unauthorized");
    }

    @GetMapping
    public ResponseEntity<List<TeachBackSession>> listSessions(@RequestHeader("Authorization") @NonNull String token) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(teachBackService.getUserSessions(userId));
    }

    @PostMapping("/from-study-set")
    public ResponseEntity<TeachBackSession> createFromStudySet(@RequestHeader("Authorization") @NonNull String token, @RequestBody @NonNull CreateTeachBackRequest req) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(teachBackService.createSession(userId, req));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TeachBackSession> getSession(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(teachBackService.getSession(id));
    }

    @PostMapping
    public ResponseEntity<TeachBackSession> createSession(@RequestHeader("Authorization") @NonNull String token, @RequestBody @NonNull CreateTeachBackRequest req) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(teachBackService.createSession(userId, req));
    }

    @PostMapping("/{id}/submit")
    public ResponseEntity<TeachBackSession> submitExplanation(@PathVariable @NonNull UUID id, @RequestBody @NonNull SubmitTeachBackRequest req) {
        return ResponseEntity.ok(teachBackService.submitExplanation(id, req));
    }

    @PostMapping("/{id}/evaluate")
    public ResponseEntity<TeachBackSession> evaluate(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(teachBackService.evaluate(id));
    }

    @GetMapping("/{id}/essentials")
    public ResponseEntity<java.util.Map<String, Object>> getEssentials(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(teachBackService.essentialsFor(id));
    }

    @PostMapping("/{id}/challenge/start")
    public ResponseEntity<java.util.Map<String, Object>> startChallenge(@PathVariable @NonNull UUID id) {
        java.util.List<java.util.Map<String, Object>> messages = teachBackService.startChallenge(id);
        return ResponseEntity.ok(java.util.Map.of("messages", messages));
    }

    @PostMapping("/{id}/challenge/respond")
    public ResponseEntity<java.util.Map<String, Object>> respondToChallenge(@PathVariable @NonNull UUID id, @RequestBody java.util.Map<String, String> body) {
        String message = body != null ? body.getOrDefault("message", "") : "";
        TeachBackService.ChallengeResult result = teachBackService.respondToChallenge(id, message);
        java.util.Map<String, Object> res = new java.util.HashMap<>();
        res.put("messages", result.getMessages());
        res.put("convinced", result.isConvinced());
        return ResponseEntity.ok(res);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSession(@PathVariable @NonNull UUID id) {
        teachBackService.deleteSession(id);
        return ResponseEntity.noContent().build();
    }
}
