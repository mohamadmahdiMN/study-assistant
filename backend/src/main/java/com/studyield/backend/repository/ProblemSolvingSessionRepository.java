package com.studyield.backend.repository;

import com.studyield.backend.entity.ProblemSolvingSession;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ProblemSolvingSessionRepository extends JpaRepository<ProblemSolvingSession, UUID> {
    List<ProblemSolvingSession> findByUser_IdOrderByCreatedAtDesc(UUID userId);
}
