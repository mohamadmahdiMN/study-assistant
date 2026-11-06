package com.studyield.backend.repository;

import com.studyield.backend.entity.StudySet;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface StudySetRepository extends JpaRepository<StudySet, UUID> {
    List<StudySet> findByUser_IdOrderByCreatedAtDesc(UUID userId);
    List<StudySet> findByIsPublicTrueOrderByCreatedAtDesc();
}
