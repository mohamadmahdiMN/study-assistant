package com.studyield.backend.controller;

import com.studyield.backend.dto.LearningPathDtos.CreateLearningPathRequest;
import com.studyield.backend.entity.LearningPath;
import com.studyield.backend.security.JwtTokenProvider;
import com.studyield.backend.service.LearningPathService;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping("/learning-paths")
@CrossOrigin
@SuppressWarnings("null")
public class LearningPathController {

    private final LearningPathService learningPathService;
    private final JwtTokenProvider tokenProvider;

    public LearningPathController(LearningPathService learningPathService, JwtTokenProvider tokenProvider) {
        this.learningPathService = learningPathService;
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
    public ResponseEntity<List<LearningPath>> listPaths(@RequestHeader("Authorization") @NonNull String token) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(learningPathService.getUserPaths(userId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<LearningPath> getPath(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(learningPathService.getPath(id));
    }

    @PostMapping
    public ResponseEntity<LearningPath> createPath(@RequestHeader("Authorization") @NonNull String token, @RequestBody @NonNull CreateLearningPathRequest req) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(learningPathService.createPath(userId, req));
    }

    @PostMapping("/generate")
    public ResponseEntity<LearningPath> generatePath(@RequestHeader("Authorization") @NonNull String token, @RequestBody @NonNull CreateLearningPathRequest req) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(learningPathService.generatePath(userId, req));
    }

    @PostMapping("/{id}/steps/{stepId}/complete")
    public ResponseEntity<LearningPath> completeStep(@PathVariable @NonNull UUID id, @PathVariable @NonNull String stepId) {
        return ResponseEntity.ok(learningPathService.completeStep(id, stepId));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePath(@PathVariable @NonNull UUID id) {
        learningPathService.deletePath(id);
        return ResponseEntity.noContent().build();
    }
}
