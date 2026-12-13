package com.studyield.backend.controller;

import com.studyield.backend.dto.ExamDtos.CreateExamCloneRequest;
import com.studyield.backend.dto.ExamDtos.SubmitExamAttemptRequest;
import com.studyield.backend.entity.ExamAttempt;
import com.studyield.backend.entity.ExamClone;
import com.studyield.backend.entity.ExamQuestion;
import com.studyield.backend.security.JwtTokenProvider;
import com.studyield.backend.service.ExamCloneService;
import com.studyield.backend.repository.*;
import com.studyield.backend.entity.ExamBookmark;
import com.studyield.backend.security.ResourceAccess;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.security.Principal;
import java.util.stream.Collectors;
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

    @org.springframework.beans.factory.annotation.Autowired private ExamBookmarkRepository bookmarks;
    @org.springframework.beans.factory.annotation.Autowired private ExamAttemptRepository attempts;
    @org.springframework.beans.factory.annotation.Autowired private ExamQuestionRepository questions;

    private ExamQuestion owned(UUID id) {
        var question = questions.findById(id).orElseThrow(IllegalArgumentException::new);
        ResourceAccess.requireOwner(question.getExamClone().getUser().getId());
        return question;
    }

    @GetMapping("/bookmarks")
    @Transactional(readOnly=true)
    public List<Map<String,Object>> getBookmarks(Principal principal) {
        return bookmarks.findByUser_IdOrderByCreatedAtDesc(UUID.fromString(principal.getName())).stream().map(b -> {
            var q = b.getQuestion();
            var exam = q.getExamClone();
            Map<String,Object> row = new LinkedHashMap<>();
            row.put("id", q.getId());
            row.put("question",q.getQuestion());
            row.put("options",q.getOptions());
            row.put("correctAnswer",q.getCorrectAnswer());
            row.put("difficulty",exam.getDifficultyLevel());
            row.put("topic",exam.getTargetExam());
            row.put("examCloneId",exam.getId());
            row.put("examTitle",exam.getTitle());
            row.put("bookmarkNote",b.getNotes());
            row.put("bookmarkedAt",b.getCreatedAt());
            return row;
        }).toList();
    }

    @GetMapping("/badges")
    public List<Map<String,String>> getBadges() {
        return List.of(
            Map.of("id","first","slug","first","name","First exam","description","Complete an exam","icon","Award","color","#2563eb","category","Exams"),
            Map.of("id","perfect","slug","perfect","name","Perfect score","description","Score 100% on an exam","icon","Trophy","color","#ca8a04","category","Exams"),
            Map.of("id","five","slug","five","name","Practice pays","description","Complete five attempts","icon","Star","color","#15803d","category","Exams"));
    }

    @GetMapping("/badges/user")
    public List<Map<String,String>> getUserBadges(Principal principal) {
        var history = attempts.findByUser_IdOrderByStartedAtDesc(UUID.fromString(principal.getName())).reversed();
        List<Map<String,String>> earned = new java.util.ArrayList<>();
        for (var badge : getBadges()) {
            var match = history.stream().filter(a -> !badge.get("id").equals("perfect") || a.getScore() == 100)
                    .skip(badge.get("id").equals("five") ? 4 : 0).findFirst();
            match.ifPresent(a -> {
                var row = new LinkedHashMap<>(badge);
                row.put("earnedAt",a.getStartedAt().toString());
                earned.add(row);
            });
        }
        return earned;
    }

    @GetMapping("/leaderboard")
    @Transactional(readOnly=true)
    public Map<String,Object> getLeaderboard(Principal principal, @RequestParam(defaultValue="weekly") String period) {
        var start = LocalDateTime.now().minusDays("monthly".equals(period)?30:7);
        var groups = attempts.findAll().stream().filter(a -> "all_time".equals(period) || a.getStartedAt().isAfter(start))
                .collect(Collectors.groupingBy(ExamAttempt::getUserId));
        List<Map<String,Object>> rows = new java.util.ArrayList<>();
        groups.forEach((id,group) -> {
            var summary = group.stream().mapToDouble(ExamAttempt::getScore).summaryStatistics();
            Map<String,Object> row = new LinkedHashMap<>();
            row.put("userId",id);
            row.put("name",group.getFirst().getUser().getName());
            row.put("totalExams",group.size());
            row.put("totalCorrect",group.stream().mapToInt(ExamAttempt::getScoreObtained).sum());
            row.put("avgScore",Math.round(summary.getAverage()));
            row.put("bestScore",summary.getMax());
            rows.add(row);
        });
        rows.sort(java.util.Comparator.<Map<String,Object>>comparingInt(row -> (int)row.get("totalCorrect")).reversed());
        for (int i=0;i<rows.size();i++) rows.get(i).put("rank",i+1);
        Map<String,Object> result = new LinkedHashMap<>();
        result.put("leaderboard",rows.stream().limit(20).toList());
        result.put("userRank",rows.stream().filter(r->principal.getName().equals(r.get("userId"))).findFirst().orElse(null));
        return result;
    }

    @GetMapping("/templates/list")
    public List<Map<String,Object>> getTemplates() {
        return List.of(template("Science",List.of("Biology","Chemistry","Physics")),
                template("Math",List.of("Algebra","Geometry","Calculus")),
                template("Computing",List.of("Programming","Databases","Networks")));
    }

    private Map<String,Object> template(String name,List<String> subjects) {
        return Map.of("id",name,"slug",name,"name",name,"category",name,"subjects",subjects,
                "description",String.join(", ",subjects),"questionTypes",List.of("multiple_choice"),
                "difficultyDistribution",Map.of("easy",0,"medium",100,"hard",0));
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

    @Transactional
    @PostMapping("/review/{questionId}")
    public ResponseEntity<Map<String, Object>> completeReview(@PathVariable @NonNull UUID questionId,
                                                              @RequestBody(required = false) Map<String, Object> body) {
        var q = owned(questionId);
        q.repetitions = body != null && Boolean.TRUE.equals(body.get("correct")) ? Objects.requireNonNullElse(q.repetitions,0)+1 : 0;
        q.nextReviewAt = q.repetitions == 0 ? LocalDateTime.now().plusMinutes(10)
                : LocalDateTime.now().plusDays(1L << Math.min(6,q.repetitions-1));
        return ResponseEntity.ok(Map.of("ok",true,"nextReviewAt",q.nextReviewAt));
    }

    @GetMapping("/{id}/attempt")
    public ResponseEntity<List<ExamAttempt>> getAttempts(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(examCloneService.getExamAttempts(id));
    }

    @PostMapping("/bookmarks/{questionId}")
    @Transactional
    public Map<String,Object> addBookmark(@PathVariable UUID questionId, @RequestBody(required=false) Map<String,String> body) {
        var q = owned(questionId);
        var user = q.getExamClone().getUser();
        var bookmark = bookmarks.findByUser_IdAndQuestion_Id(user.getId(),questionId).orElseGet(ExamBookmark::new);
        bookmark.setUser(user);
        bookmark.setQuestion(q);
        if (body != null) bookmark.setNotes(body.getOrDefault("note",body.get("notes")));
        bookmarks.save(bookmark);
        return Map.of("ok",true,"questionId",questionId);
    }

    @DeleteMapping("/bookmarks/{questionId}")
    @Transactional
    public void removeBookmark(@PathVariable UUID questionId, Principal principal) {
        bookmarks.findByUser_IdAndQuestion_Id(UUID.fromString(principal.getName()),questionId).ifPresent(bookmarks::delete);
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
