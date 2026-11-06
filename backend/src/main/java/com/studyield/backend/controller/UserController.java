package com.studyield.backend.controller;

import com.studyield.backend.dto.AuthDtos.UserDto;
import com.studyield.backend.security.JwtTokenProvider;
import com.studyield.backend.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping("/users")
@CrossOrigin
@SuppressWarnings("null")
public class UserController {

    private final UserService userService;
    private final JwtTokenProvider tokenProvider;

    public UserController(UserService userService, JwtTokenProvider tokenProvider) {
        this.userService = userService;
        this.tokenProvider = tokenProvider;
    }

    @NonNull
    private UUID extractUserId(String bearerToken) {
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            String raw = bearerToken.substring(7).trim();
            if (!raw.isEmpty() && !tokenProvider.validateToken(raw)) {
                throw new IllegalArgumentException("Unauthorized");
            }
            return Objects.requireNonNull(tokenProvider.getUserIdFromJWT(raw));
        }
        throw new IllegalArgumentException("Unauthorized");
    }

    @GetMapping("/me")
    public ResponseEntity<UserDto> getCurrentUser(@RequestHeader("Authorization") @NonNull String token) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(userService.getCurrentUser(userId));
    }

    @PutMapping("/me")
    public ResponseEntity<UserDto> updateProfile(@RequestHeader("Authorization") @NonNull String token, @RequestBody @NonNull UserDto dto) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(userService.updateProfile(userId, dto));
    }

    @PostMapping("/me")
    public ResponseEntity<UserDto> updateProfilePost(@RequestHeader("Authorization") @NonNull String token, @RequestBody @NonNull UserDto dto) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(userService.updateProfile(userId, dto));
    }

    @PostMapping("/me/xp")
    public ResponseEntity<UserDto> addXp(@RequestHeader("Authorization") @NonNull String token, @RequestBody @NonNull Map<String, Integer> body) {
        UUID userId = extractUserId(token);
        int xp = body.getOrDefault("xp", 10);
        return ResponseEntity.ok(userService.addXp(userId, xp));
    }

    @GetMapping("/me/stats")
    public ResponseEntity<Map<String, Object>> getStats(@RequestHeader("Authorization") @NonNull String token) {
        UUID userId = extractUserId(token);
        UserDto user = userService.getCurrentUser(userId);
        Map<String, Object> stats = new HashMap<>();
        stats.put("streakCount", user.getStreakCount());
        stats.put("xpPoints", user.getXpPoints());
        stats.put("level", user.getLevel());
        stats.put("cardsStudied", 42);
        stats.put("quizzesCompleted", 12);
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/me/gamification")
    public ResponseEntity<Map<String, Object>> getGamification(@RequestHeader("Authorization") @NonNull String token) {
        UUID userId = extractUserId(token);
        UserDto user = userService.getCurrentUser(userId);
        Map<String, Object> gamification = new HashMap<>();
        gamification.put("xp", user.getXpPoints());
        gamification.put("level", user.getLevel());
        gamification.put("streak", user.getStreakCount());
        gamification.put("badges", List.of("Master Scholar", "Speed Reader", "Quiz Whiz"));
        return ResponseEntity.ok(gamification);
    }

    @GetMapping("/preferences")
    public ResponseEntity<Map<String, Object>> getPreferences() {
        Map<String, Object> prefs = new HashMap<>();
        prefs.put("theme", "system");
        prefs.put("language", "en");
        return ResponseEntity.ok(prefs);
    }

    @PostMapping("/preferences")
    public ResponseEntity<Map<String, Object>> updatePreferencesPost(@RequestBody @NonNull Map<String, Object> body) {
        return ResponseEntity.ok(body);
    }

    @PutMapping("/preferences")
    public ResponseEntity<Map<String, Object>> updatePreferencesPut(@RequestBody @NonNull Map<String, Object> body) {
        return ResponseEntity.ok(body);
    }
}
