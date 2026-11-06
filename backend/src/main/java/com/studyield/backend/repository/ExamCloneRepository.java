package com.studyield.backend.repository;

import com.studyield.backend.entity.ExamClone;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ExamCloneRepository extends JpaRepository<ExamClone, UUID> {
    List<ExamClone> findByUser_IdOrderByCreatedAtDesc(UUID userId);
}
