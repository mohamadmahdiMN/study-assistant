package com.studyield.backend.repository;

import com.studyield.backend.entity.Flashcard;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface FlashcardRepository extends JpaRepository<Flashcard, UUID> {
    List<Flashcard> findByStudySet_Id(UUID studySetId);
    List<Flashcard> findByStudySet_User_Id(UUID userId);
}
