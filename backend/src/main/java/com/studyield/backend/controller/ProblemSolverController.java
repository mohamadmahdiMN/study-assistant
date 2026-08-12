package com.studyield.backend.controller;

import com.studyield.backend.dto.ProblemSolverDtos.SolveProblemRequest;
import com.studyield.backend.entity.ProblemSolvingSession;
import com.studyield.backend.security.JwtTokenProvider;
import com.studyield.backend.service.ProblemSolverService;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping("/problem-solver")
@CrossOrigin
@SuppressWarnings("null")
public class ProblemSolverController {

    private final ProblemSolverService problemSolverService;
    private final JwtTokenProvider tokenProvider;

    public ProblemSolverController(ProblemSolverService problemSolverService, JwtTokenProvider tokenProvider) {
        this.problemSolverService = problemSolverService;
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
    public ResponseEntity<List<ProblemSolvingSession>> listSessions(@RequestHeader("Authorization") @NonNull String token) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(problemSolverService.getUserSessions(userId));
    }

    @GetMapping("/bookmarks")
    public ResponseEntity<List<Object>> getBookmarks() {
        return ResponseEntity.ok(Collections.emptyList());
    }

    @PostMapping("/batch/extract")
    public ResponseEntity<List<Object>> batchExtract(@RequestBody Object body) {
        return ResponseEntity.ok(Collections.emptyList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProblemSolvingSession> getSession(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(problemSolverService.getSession(id));
    }

    @PostMapping
    public ResponseEntity<ProblemSolvingSession> solveProblem(@RequestHeader("Authorization") @NonNull String token, @RequestBody @NonNull SolveProblemRequest req) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(problemSolverService.solveProblem(userId, req));
    }
}
