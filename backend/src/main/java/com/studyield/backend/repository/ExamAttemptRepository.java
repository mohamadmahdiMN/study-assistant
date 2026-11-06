package com.studyield.backend.repository;

import com.studyield.backend.entity.ExamAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ExamAttemptRepository extends JpaRepository<ExamAttempt, UUID> {
    List<ExamAttempt> findByUser_IdOrderByStartedAtDesc(UUID userId);
    List<ExamAttempt> findByExamClone_IdOrderByStartedAtDesc(UUID examCloneId);
}
