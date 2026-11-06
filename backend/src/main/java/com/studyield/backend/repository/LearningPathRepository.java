package com.studyield.backend.repository;

import com.studyield.backend.entity.LearningPath;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface LearningPathRepository extends JpaRepository<LearningPath, UUID> {
    List<LearningPath> findByUser_IdOrderByCreatedAtDesc(UUID userId);
}
