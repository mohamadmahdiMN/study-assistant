package com.studyield.backend.repository;

import com.studyield.backend.entity.TeachBackSession;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface TeachBackSessionRepository extends JpaRepository<TeachBackSession, UUID> {
    List<TeachBackSession> findByUserIdOrderByCreatedAtDesc(UUID userId);
}
