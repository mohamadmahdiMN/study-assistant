package com.studyield.backend.controller;

import com.studyield.backend.entity.Notification;
import com.studyield.backend.security.JwtTokenProvider;
import com.studyield.backend.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping("/notifications")
@CrossOrigin
@SuppressWarnings("null")
public class NotificationController {

    private final NotificationService notificationService;
    private final JwtTokenProvider tokenProvider;
    private final com.studyield.backend.service.UserService userService;

    public NotificationController(NotificationService notificationService, JwtTokenProvider tokenProvider, com.studyield.backend.service.UserService userService) {
        this.notificationService = notificationService;
        this.tokenProvider = tokenProvider;
        this.userService = userService;
    }

    @NonNull
    private UUID extractUserId(String bearerToken) {
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return Objects.requireNonNull(tokenProvider.getUserIdFromJWT(bearerToken.substring(7)));
        }
        throw new IllegalArgumentException("Unauthorized");
    }

    @GetMapping
    public ResponseEntity<List<Notification>> listNotifications(@RequestHeader("Authorization") @NonNull String token) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(notificationService.getUserNotifications(userId));
    }

    @PostMapping("/{id}/read")
    public ResponseEntity<Notification> markAsRead(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(notificationService.markAsRead(id));
    }

    @PutMapping("/{id}/read")
    public ResponseEntity<Notification> markAsReadPut(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(notificationService.markAsRead(id));
    }

    @PostMapping("/read-all")
    public ResponseEntity<Void> markAllAsRead(@RequestHeader("Authorization") @NonNull String token) {
        UUID userId = extractUserId(token);
        notificationService.markAllAsRead(userId);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/read-all")
    public ResponseEntity<Void> markAllAsReadPut(@RequestHeader("Authorization") @NonNull String token) {
        UUID userId = extractUserId(token);
        notificationService.markAllAsRead(userId);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteNotification(@PathVariable @NonNull UUID id) {
        notificationService.deleteNotification(id);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> deleteAllNotifications(@RequestHeader("Authorization") @NonNull String token) {
        notificationService.deleteAll(extractUserId(token));
        return ResponseEntity.ok().build();
    }

    private Map<String, Boolean> preferences(UUID userId) {
        Map<String, Boolean> prefs = new HashMap<>(Map.of("emailNotifications", true, "pushNotifications", true, "studyReminders", true, "streakAlerts", true));
        Object stored = userService.getPreferences(userId).get("notifications");
        if (stored instanceof Map<?, ?> values) values.forEach((key, value) -> {
            if (key instanceof String name && value instanceof Boolean enabled) prefs.put(name, enabled);
        });
        return prefs;
    }

    @GetMapping("/preferences")
    public ResponseEntity<Map<String, Boolean>> getPreferences(@RequestHeader("Authorization") String token) {
        return ResponseEntity.ok(preferences(extractUserId(token)));
    }

    @RequestMapping(value = "/preferences", method = {RequestMethod.POST, RequestMethod.PUT})
    public ResponseEntity<Map<String, Boolean>> updatePreferences(@RequestHeader("Authorization") String token, @RequestBody Map<String, Boolean> body) {
        UUID userId = extractUserId(token);
        Map<String, Boolean> prefs = preferences(userId);
        prefs.putAll(body);
        userService.updatePreferences(userId, Map.of("notifications", prefs));
        return ResponseEntity.ok(prefs);
    }
}
