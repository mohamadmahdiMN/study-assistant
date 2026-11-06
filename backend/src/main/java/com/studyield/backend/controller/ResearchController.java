package com.studyield.backend.controller;

import com.studyield.backend.dto.ResearchDtos.CreateResearchRequest;
import com.studyield.backend.entity.ResearchSession;
import com.studyield.backend.security.JwtTokenProvider;
import com.studyield.backend.service.ResearchService;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping("/research")
@CrossOrigin
@SuppressWarnings("null")
public class ResearchController {

    private final ResearchService researchService;
    private final JwtTokenProvider tokenProvider;

    public ResearchController(ResearchService researchService, JwtTokenProvider tokenProvider) {
        this.researchService = researchService;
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
    public ResponseEntity<List<ResearchSession>> listSessions(@RequestHeader("Authorization") @NonNull String token) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(researchService.getUserSessions(userId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ResearchSession> getSession(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(researchService.getSession(id));
    }

    @PostMapping
    public ResponseEntity<ResearchSession> createSession(@RequestHeader("Authorization") @NonNull String token, @RequestBody @NonNull CreateResearchRequest req) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(researchService.createSession(userId, req));
    }

    @PostMapping("/{id}/start")
    public ResponseEntity<ResearchSession> startSession(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(researchService.startSession(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSession(@PathVariable @NonNull UUID id) {
        researchService.deleteSession(id);
        return ResponseEntity.noContent().build();
    }
}
