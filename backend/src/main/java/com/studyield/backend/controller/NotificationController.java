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

    public NotificationController(NotificationService notificationService, JwtTokenProvider tokenProvider) {
        this.notificationService = notificationService;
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
        return ResponseEntity.ok().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> deleteAllNotifications(@RequestHeader("Authorization") @NonNull String token) {
        return ResponseEntity.ok().build();
    }

    @GetMapping("/preferences")
    public ResponseEntity<Map<String, Boolean>> getPreferences() {
        Map<String, Boolean> prefs = new HashMap<>();
        prefs.put("emailNotifications", true);
        prefs.put("pushNotifications", true);
        prefs.put("studyReminders", true);
        prefs.put("streakAlerts", true);
        return ResponseEntity.ok(prefs);
    }

    @PostMapping("/preferences")
    public ResponseEntity<Map<String, Boolean>> updatePreferencesPost(@RequestBody @NonNull Map<String, Boolean> body) {
        return ResponseEntity.ok(body);
    }

    @PutMapping("/preferences")
    public ResponseEntity<Map<String, Boolean>> updatePreferencesPut(@RequestBody @NonNull Map<String, Boolean> body) {
        return ResponseEntity.ok(body);
    }
}
