package com.studyield.backend.repository;

import com.studyield.backend.entity.ExamQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ExamQuestionRepository extends JpaRepository<ExamQuestion, UUID> {
    List<ExamQuestion> findByExamClone_IdOrderByQuestionNumberAsc(UUID examCloneId);
}
