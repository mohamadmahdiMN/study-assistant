package com.studyield.backend.repository;

import com.studyield.backend.entity.ExamBookmark;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExamBookmarkRepository extends JpaRepository<ExamBookmark, UUID> {
    void deleteByQuestion_ExamClone_Id(UUID examId);
    List<ExamBookmark> findByUser_IdOrderByCreatedAtDesc(UUID userId);
    Optional<ExamBookmark> findByUser_IdAndQuestion_Id(UUID userId, UUID questionId);
}
