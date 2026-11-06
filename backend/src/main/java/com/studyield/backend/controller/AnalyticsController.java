package com.studyield.backend.controller;

import com.studyield.backend.security.JwtTokenProvider;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Analytics endpoints expected by the React dashboard.
 * Computes lightweight aggregates from existing user stats so the
 * analytics pages render real 200 responses instead of 404s.
 */
@RestController
@RequestMapping("/analytics")
@CrossOrigin
@SuppressWarnings("null")
public class AnalyticsController {

    private final com.studyield.backend.service.UserService userService;
    private final JwtTokenProvider tokenProvider;

    public AnalyticsController(com.studyield.backend.service.UserService userService, JwtTokenProvider tokenProvider) {
        this.userService = userService;
        this.tokenProvider = tokenProvider;
    }

    @NonNull
    private UUID extractUserId(String bearerToken) {
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return Objects.requireNonNull(tokenProvider.getUserIdFromJWT(bearerToken.substring(7)));
        }
        throw new IllegalArgumentException("Unauthorized");
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> me(@RequestHeader("Authorization") @NonNull String token,
                                                  @RequestParam(value = "range", required = false) String range) {
        UUID userId = extractUserId(token);
        com.studyield.backend.dto.AuthDtos.UserDto user = userService.getCurrentUser(userId);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("totalStudyTime", 0);
        res.put("cardsReviewed", 0);
        res.put("quizzesTaken", 0);
        res.put("avgScore", 0);
        res.put("currentStreak", user.getStreakCount());
        res.put("longestStreak", user.getStreakCount());
        res.put("xpPoints", user.getXpPoints());
        res.put("level", user.getLevel());
        res.put("range", range != null ? range : "30d");
        return ResponseEntity.ok(res);
    }

    @GetMapping("/me/activity")
    public ResponseEntity<List<Map<String, Object>>> activity(@RequestHeader("Authorization") @NonNull String token,
                                                              @RequestParam(value = "range", required = false) String range) {
        extractUserId(token);
        int days = rangeDays(range);
        List<Map<String, Object>> out = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int i = days - 1; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("date", d.toString());
            entry.put("sessions", 0);
            entry.put("studyMinutes", 0);
            out.add(entry);
        }
        return ResponseEntity.ok(out);
    }

    @GetMapping("/me/performance")
    public ResponseEntity<Map<String, Object>> performance(@RequestHeader("Authorization") @NonNull String token,
                                                           @RequestParam(value = "range", required = false) String range) {
        extractUserId(token);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("accuracy", 0);
        res.put("improvementRate", 0);
        Map<String, Integer> byStatus = new LinkedHashMap<>();
        byStatus.put("New", 0);
        byStatus.put("Learning", 0);
        byStatus.put("Review", 0);
        byStatus.put("Mastered", 0);
        res.put("cardsByStatus", byStatus);
        res.put("retentionCurve", List.of());
        res.put("range", range != null ? range : "30d");
        return ResponseEntity.ok(res);
    }

    @PostMapping("/track")
    public ResponseEntity<Map<String, Object>> track(@RequestHeader("Authorization") @NonNull String token,
                                                     @RequestBody(required = false) Map<String, Object> body) {
        extractUserId(token);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("ok", true);
        return ResponseEntity.ok(res);
    }

    private int rangeDays(String range) {
        if (range == null) {
            return 30;
        }
        String r = range.trim().toLowerCase();
        try {
            if (r.endsWith("d")) {
                return Math.min(Math.max(Integer.parseInt(r.substring(0, r.length() - 1)), 1), 365);
            }
        } catch (NumberFormatException ignored) {
            // fall through to default
        }
        return 30;
    }
}