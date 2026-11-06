package com.studyield.backend.repository;

import com.studyield.backend.entity.ResearchSession;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ResearchSessionRepository extends JpaRepository<ResearchSession, UUID> {
    List<ResearchSession> findByUser_IdOrderByCreatedAtDesc(UUID userId);
}
