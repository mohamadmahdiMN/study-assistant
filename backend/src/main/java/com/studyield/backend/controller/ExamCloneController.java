package com.studyield.backend.controller;

import com.studyield.backend.dto.ExamDtos.CreateExamCloneRequest;
import com.studyield.backend.dto.ExamDtos.SubmitExamAttemptRequest;
import com.studyield.backend.entity.ExamAttempt;
import com.studyield.backend.entity.ExamClone;
import com.studyield.backend.entity.ExamQuestion;
import com.studyield.backend.security.JwtTokenProvider;
import com.studyield.backend.service.ExamCloneService;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping("/exam-clones")
@CrossOrigin
@SuppressWarnings("null")
public class ExamCloneController {

    private final ExamCloneService examCloneService;
    private final JwtTokenProvider tokenProvider;

    public ExamCloneController(ExamCloneService examCloneService, JwtTokenProvider tokenProvider) {
        this.examCloneService = examCloneService;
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
    public ResponseEntity<List<ExamClone>> listExams(@RequestHeader("Authorization") @NonNull String token) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(examCloneService.getUserExams(userId));
    }

    @GetMapping("/review-queue")
    public ResponseEntity<List<Object>> getReviewQueue() {
        return ResponseEntity.ok(Collections.emptyList());
    }

    @GetMapping("/bookmarks")
    public ResponseEntity<List<Object>> getBookmarks() {
        return ResponseEntity.ok(Collections.emptyList());
    }

    @GetMapping("/badges")
    public ResponseEntity<List<Object>> getBadges() {
        return ResponseEntity.ok(Collections.emptyList());
    }

    @GetMapping("/badges/user")
    public ResponseEntity<List<Object>> getUserBadges() {
        return ResponseEntity.ok(Collections.emptyList());
    }

    @GetMapping("/leaderboard")
    public ResponseEntity<List<Object>> getLeaderboard() {
        return ResponseEntity.ok(Collections.emptyList());
    }

    @GetMapping("/templates/list")
    public ResponseEntity<List<Object>> getTemplates() {
        return ResponseEntity.ok(Collections.emptyList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ExamClone> getExam(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(examCloneService.getExam(id));
    }

    @GetMapping("/{id}/questions")
    public ResponseEntity<List<ExamQuestion>> getExamQuestions(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(examCloneService.getExamQuestions(id));
    }

    @PostMapping
    public ResponseEntity<ExamClone> createExamClone(@RequestHeader("Authorization") @NonNull String token, @RequestBody @NonNull CreateExamCloneRequest req) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(examCloneService.createExamClone(userId, req));
    }

    @PostMapping("/{id}/attempt")
    public ResponseEntity<ExamAttempt> submitAttempt(@RequestHeader("Authorization") @NonNull String token, @PathVariable @NonNull UUID id, @RequestBody @NonNull SubmitExamAttemptRequest req) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(examCloneService.submitAttempt(userId, id, req));
    }

    @GetMapping("/{id}/attempt")
    public ResponseEntity<List<Object>> getAttempts(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(Collections.emptyList());
    }
}
