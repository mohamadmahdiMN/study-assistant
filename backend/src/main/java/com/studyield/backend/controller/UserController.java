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

    @org.springframework.beans.factory.annotation.Autowired private com.studyield.backend.service.AccountLinks links;

    @DeleteMapping("/me")
    public void delete(java.security.Principal principal) { links.delete(UUID.fromString(principal.getName())); }

    @jakarta.persistence.PersistenceContext private jakarta.persistence.EntityManager em;
    @org.springframework.beans.factory.annotation.Autowired private ExamCloneController examController;
    private final UserService userService;
    private final JwtTokenProvider tokenProvider;
    private final com.studyield.backend.repository.FlashcardRepository flashcards;
    private final com.studyield.backend.repository.QuizAttemptRepository attempts;

    public UserController(UserService userService, JwtTokenProvider tokenProvider, com.studyield.backend.repository.FlashcardRepository flashcards, com.studyield.backend.repository.QuizAttemptRepository attempts) {
        this.userService = userService;
        this.tokenProvider = tokenProvider;
        this.flashcards = flashcards;
        this.attempts = attempts;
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
    public ResponseEntity<UserDto> addXp(@RequestHeader("Authorization") @NonNull String token, @RequestBody @NonNull Map<String, Object> body) {
        UUID userId = extractUserId(token);
        if (!"match_complete".equals(body.get("type"))) return ResponseEntity.ok(userService.getCurrentUser(userId));
        return ResponseEntity.ok(userService.addXp(userId,50));
    }

    @GetMapping("/me/stats")
    public ResponseEntity<Map<String, Object>> getStats(@RequestHeader("Authorization") @NonNull String token) {
        UUID userId = extractUserId(token);
        UserDto user = userService.getCurrentUser(userId);
        Map<String, Object> stats = new HashMap<>();
        stats.put("streakCount", user.getStreakCount());
        stats.put("xpPoints", user.getXpPoints());
        stats.put("level", user.getLevel());
        stats.put("cardsStudied", em.createQuery("select count(r) from CardReview r where r.user.id=:id",Long.class).setParameter("id",userId).getSingleResult());
        stats.put("flashcardsCount", flashcards.findByStudySet_User_Id(userId).size());
        stats.put("quizzesCompleted", attempts.findByUser_IdOrderByStartedAtDesc(userId).size());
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
        gamification.put("dailyXp",em.find(com.studyield.backend.entity.User.class,userId).dailyXp());
        gamification.put("badges",examController.getUserBadges(userId::toString));
        return ResponseEntity.ok(gamification);
    }

    @GetMapping("/preferences")
    public ResponseEntity<Map<String, Object>> getPreferences(@RequestHeader("Authorization") String token) {
        return ResponseEntity.ok(userService.getPreferences(extractUserId(token)));
    }

    @RequestMapping(value = "/preferences", method = {RequestMethod.POST, RequestMethod.PUT})
    public ResponseEntity<Map<String, Object>> updatePreferences(@RequestHeader("Authorization") String token, @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(userService.updatePreferences(extractUserId(token), body));
    }
}
