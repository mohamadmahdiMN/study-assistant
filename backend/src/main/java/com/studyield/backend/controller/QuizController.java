package com.studyield.backend.controller;

import com.studyield.backend.dto.QuizDtos.CreateQuizRequest;
import com.studyield.backend.dto.QuizDtos.SubmitQuizAttemptRequest;
import com.studyield.backend.entity.Quiz;
import com.studyield.backend.entity.QuizAttempt;
import com.studyield.backend.entity.QuizQuestion;
import com.studyield.backend.security.JwtTokenProvider;
import com.studyield.backend.service.QuizService;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping("/quizzes")
@CrossOrigin
@SuppressWarnings("null")
public class QuizController {

    private final QuizService quizService;
    private final JwtTokenProvider tokenProvider;

    public QuizController(QuizService quizService, JwtTokenProvider tokenProvider) {
        this.quizService = quizService;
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
    public ResponseEntity<List<Quiz>> listQuizzes(@RequestHeader("Authorization") @NonNull String token) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(quizService.getUserQuizzes(userId));
    }

    @PostMapping("/generate")
    public ResponseEntity<Quiz> generateQuiz(@RequestHeader("Authorization") @NonNull String token, @RequestBody @NonNull CreateQuizRequest req) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(quizService.createQuiz(userId, req));
    }

    @GetMapping("/study-set/{studySetId}")
    public ResponseEntity<List<Quiz>> getQuizzesByStudySet(@PathVariable @NonNull UUID studySetId) {
        return ResponseEntity.ok(quizService.getStudySetQuizzes(studySetId));
    }

    @GetMapping("/attempts/{attemptId}")
    public ResponseEntity<Object> getAttemptDetail(@PathVariable @NonNull UUID attemptId) {
        return ResponseEntity.ok(quizService.getAttemptDetail(attemptId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Quiz> getQuiz(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(quizService.getQuiz(id));
    }

    @GetMapping("/{id}/questions")
    public ResponseEntity<List<QuizQuestion>> getQuizQuestions(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(quizService.getQuizQuestions(id));
    }

    @PostMapping
    public ResponseEntity<Quiz> createQuiz(@RequestHeader("Authorization") @NonNull String token, @RequestBody @NonNull CreateQuizRequest req) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(quizService.createQuiz(userId, req));
    }

    /** Submit answers in the frontend's shape: {answers: [...], totalTimeSpent}. */
    @PostMapping("/{id}/attempts/submit")
    public ResponseEntity<QuizAttempt> submitAttemptAlias(@RequestHeader("Authorization") @NonNull String token,
                                                          @PathVariable @NonNull UUID id,
                                                          @RequestBody @NonNull SubmitQuizAttemptRequest req) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(quizService.submitAttempt(userId, id, req));
    }

    @PostMapping("/{id}/attempts")
    public ResponseEntity<QuizAttempt> submitAttempt(@RequestHeader("Authorization") @NonNull String token, @PathVariable @NonNull UUID id, @RequestBody @NonNull SubmitQuizAttemptRequest req) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(quizService.submitAttempt(userId, id, req));
    }

    @GetMapping("/{id}/attempts")
    public ResponseEntity<List<QuizAttempt>> getAttempts(@PathVariable UUID id) {
        return ResponseEntity.ok(quizService.getAttempts(id));
    }
}
