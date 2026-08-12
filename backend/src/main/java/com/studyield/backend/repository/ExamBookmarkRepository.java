package com.studyield.backend.repository;

import com.studyield.backend.entity.ExamBookmark;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExamBookmarkRepository extends JpaRepository<ExamBookmark, UUID> {
    List<ExamBookmark> findByUserIdOrderByCreatedAtDesc(UUID userId);
    Optional<ExamBookmark> findByUserIdAndQuestionId(UUID userId, UUID questionId);
}
