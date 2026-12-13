package com.studyield.backend.controller;

import com.studyield.backend.dto.ContentDtos.CreateStudySetRequest;
import com.studyield.backend.entity.StudySet;
import com.studyield.backend.security.JwtTokenProvider;
import com.studyield.backend.service.StudySetService;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping("/study-sets")
@CrossOrigin
@SuppressWarnings("null")
public class StudySetController {

    private final StudySetService studySetService;
    private final JwtTokenProvider tokenProvider;

    public StudySetController(StudySetService studySetService, JwtTokenProvider tokenProvider) {
        this.studySetService = studySetService;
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
    public ResponseEntity<List<StudySet>> listStudySets(@RequestHeader("Authorization") @NonNull String token) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(studySetService.getUserStudySets(userId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<StudySet> getStudySet(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(studySetService.getStudySet(id));
    }

    @PostMapping
    public ResponseEntity<StudySet> createStudySet(@RequestHeader("Authorization") @NonNull String token, @RequestBody @NonNull CreateStudySetRequest req) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(studySetService.createStudySet(userId, req));
    }

    @PutMapping("/{id}")
    public ResponseEntity<StudySet> updateStudySet(@PathVariable @NonNull UUID id, @RequestBody @NonNull CreateStudySetRequest req) {
        return ResponseEntity.ok(studySetService.updateStudySet(id, req));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteStudySet(@PathVariable @NonNull UUID id) {
        studySetService.deleteStudySet(id);
        return ResponseEntity.ok().build();
    }

    /** Spaced-repetition schedule summary consumed by the study-set detail page. */
    @GetMapping("/{id}/study-schedule")
    public ResponseEntity<Map<String, Object>> studySchedule(@PathVariable @NonNull UUID id) {
        var set = studySetService.getStudySet(id);
        var now = java.time.LocalDateTime.now();
        long days = set.examDate == null ? 0 : java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(),set.examDate);
        long unseen = set.getFlashcards().stream().filter(c->c.getLastReviewedAt()==null).count();
        long due = set.getFlashcards().stream().filter(c->c.getNextReviewAt()!=null && !c.getNextReviewAt().isAfter(now)).count();
        long fresh = set.examDate == null ? Math.min(unseen,10) : Math.ceilDiv(unseen,Math.max(1L,days));
        long minutes = fresh*2 + due;
        Map<String,Object> res = new LinkedHashMap<>();
        res.put("daysUntilExam",set.examDate == null ? null : days);
        res.put("dailyCardTarget",fresh+due);
        res.put("recommendedMinutes",minutes);
        res.put("priority",set.examDate != null && days<=3 ? "high" : due>0 ? "medium" : "low");
        res.put("todayPlan",Map.of("newCards",fresh,"reviewCards",due,"estimatedMinutes",minutes));
        res.put("examDate",set.examDate);
        return ResponseEntity.ok(res);
    }
}
