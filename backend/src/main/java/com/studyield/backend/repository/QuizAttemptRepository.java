package com.studyield.backend.repository;

import com.studyield.backend.entity.QuizAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, UUID> {
    List<QuizAttempt> findByUser_IdOrderByStartedAtDesc(UUID userId);
    List<QuizAttempt> findByQuiz_IdOrderByStartedAtDesc(UUID quizId);
}
