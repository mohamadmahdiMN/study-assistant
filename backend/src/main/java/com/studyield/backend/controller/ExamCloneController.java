package com.studyield.backend.controller;

import com.studyield.backend.dto.ExamDtos.CreateExamCloneRequest;
import com.studyield.backend.dto.ExamDtos.SubmitExamAttemptRequest;
import com.studyield.backend.entity.ExamAttempt;
import com.studyield.backend.entity.ExamClone;
import com.studyield.backend.entity.ExamQuestion;
import com.studyield.backend.security.JwtTokenProvider;
import com.studyield.backend.service.ExamCloneService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
    public ResponseEntity<List<Map<String, Object>>> getReviewQueue(@RequestHeader("Authorization") @NonNull String token) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(examCloneService.getReviewQueue(userId, 20));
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

    /** File upload for the exam-clone create flow — extracts the file's text and regenerates questions from it. */
    @PostMapping(value = "/{id}/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ExamClone> uploadExamFile(@PathVariable @NonNull UUID id,
                                                    @RequestParam(value = "file", required = false) MultipartFile file) {
        return ResponseEntity.ok(examCloneService.attachUpload(id, file));
    }

    /** Extra questions for an existing exam (generate modal). Returns the new questions. */
    @PostMapping("/{id}/generate")
    public ResponseEntity<List<ExamQuestion>> generateMoreQuestions(@PathVariable @NonNull UUID id,
                                                                    @RequestBody(required = false) Map<String, Object> body) {
        int count = 5;
        String difficulty = "medium";
        List<String> topics = List.of();
        if (body != null) {
            Object c = body.get("count");
            if (c instanceof Number n) {
                count = n.intValue();
            }
            Object d = body.get("difficulty");
            if (d instanceof String ds && !ds.isBlank() && !"match_original".equals(ds)) {
                difficulty = ds;
            }
            Object t = body.get("topics");
            if (t instanceof List<?> list) {
                topics = list.stream()
                        .filter(String.class::isInstance)
                        .map(String.class::cast)
                        .map(String::trim)
                        .filter(s -> !s.isBlank())
                        .toList();
            }
        }
        return ResponseEntity.ok(examCloneService.generateMoreQuestions(id, count, difficulty, null, topics));
    }

    @PostMapping("/{id}/generate-from-template")
    public ResponseEntity<List<ExamQuestion>> generateFromTemplate(@PathVariable @NonNull UUID id,
                                                                   @RequestBody(required = false) Map<String, Object> body) {
        String subject = "General";
        int count = 5;
        if (body != null) {
            if (body.get("subject") instanceof String s && !s.isBlank()) {
                subject = s;
            }
            if (body.get("count") instanceof Number n) {
                count = n.intValue();
            }
        }
        return ResponseEntity.ok(examCloneService.generateMoreQuestions(id, count, "medium", subject));
    }

    /** Per-exam analytics for the detail-page analytics tab. */
    @GetMapping("/{id}/analytics")
    public ResponseEntity<Map<String, Object>> examAnalytics(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(examCloneService.getExamAnalytics(id));
    }

    @GetMapping("/{id}/adaptive-questions")
    public ResponseEntity<List<ExamQuestion>> adaptiveQuestions(@PathVariable @NonNull UUID id,
                                                                @RequestParam(value = "count", required = false, defaultValue = "5") int count) {
        List<ExamQuestion> questions = new ArrayList<>(examCloneService.getExamQuestions(id));
        if (questions.size() > count) {
            return ResponseEntity.ok(questions.subList(0, count));
        }
        return ResponseEntity.ok(questions);
    }

    /** AI explanation for a single exam question (review queue). */
    @PostMapping("/questions/{questionId}/explanation")
    public ResponseEntity<Map<String, Object>> questionExplanation(@PathVariable @NonNull UUID questionId,
                                                                   @RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("explanation", examCloneService.explainQuestion(questionId,
                body != null && body.get("userAnswer") instanceof String s ? s : null));
        return ResponseEntity.ok(res);
    }

    @PostMapping("/review/{questionId}")
    public ResponseEntity<Map<String, Object>> completeReview(@PathVariable @NonNull UUID questionId,
                                                              @RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("ok", true);
        res.put("questionId", questionId.toString());
        return ResponseEntity.ok(res);
    }

    @GetMapping("/{id}/attempt")
    public ResponseEntity<List<ExamAttempt>> getAttempts(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(examCloneService.getExamAttempts(id));
    }

    @PostMapping("/bookmarks/{questionId}")
    public ResponseEntity<Map<String, Object>> addBookmark(@PathVariable @NonNull UUID questionId) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("ok", true);
        res.put("questionId", questionId.toString());
        return ResponseEntity.ok(res);
    }

    @DeleteMapping("/bookmarks/{questionId}")
    public ResponseEntity<Void> removeBookmark(@PathVariable @NonNull UUID questionId) {
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteExam(@PathVariable @NonNull UUID id) {
        examCloneService.deleteExam(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/attempt")
    public ResponseEntity<ExamAttempt> submitAttempt(@RequestHeader("Authorization") @NonNull String token, @PathVariable @NonNull UUID id, @RequestBody @NonNull SubmitExamAttemptRequest req) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(examCloneService.submitAttempt(userId, id, req));
    }
}
