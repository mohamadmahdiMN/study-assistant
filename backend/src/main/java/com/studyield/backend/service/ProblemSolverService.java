package com.studyield.backend.service;

import com.studyield.backend.dto.ProblemSolverDtos.SolveProblemRequest;
import com.studyield.backend.entity.ProblemSolvingSession;
import com.studyield.backend.entity.User;
import com.studyield.backend.repository.ProblemSolvingSessionRepository;
import com.studyield.backend.repository.UserRepository;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@SuppressWarnings("null")
public class ProblemSolverService {

    private final ProblemSolvingSessionRepository sessionRepository;
    private final UserRepository userRepository;

    public ProblemSolverService(ProblemSolvingSessionRepository sessionRepository, UserRepository userRepository) {
        this.sessionRepository = sessionRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<ProblemSolvingSession> getUserSessions(@NonNull UUID userId) {
        return sessionRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public ProblemSolvingSession getSession(@NonNull UUID id) {
        return sessionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Problem solving session not found with ID: " + id));
    }

    @Transactional
    public ProblemSolvingSession solveProblem(@NonNull UUID userId, @NonNull SolveProblemRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));

        String solutionJson = "{\"steps\": [{\"title\": \"Identify given parameters\", \"explanation\": \"Examine problem statement.\"}, {\"title\": \"Apply core principle\", \"explanation\": \"Formulate mathematical transformation.\"}, {\"title\": \"Compute result\", \"explanation\": \"Final output computed.\"}]}";

        ProblemSolvingSession session = ProblemSolvingSession.builder()
                .user(user)
                .problemInput(req.getProblem())
                .subject(req.getSubject() != null ? req.getSubject() : "Mathematics")
                .solutionOutputJson(solutionJson)
                .mode("single")
                .build();

        return Objects.requireNonNull(sessionRepository.save(session));
    }
}
