package com.studyield.backend.repository;

import com.studyield.backend.entity.DocumentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface DocumentRepository extends JpaRepository<DocumentEntity, UUID> {
    List<DocumentEntity> findByUser_IdOrderByCreatedAtDesc(UUID userId);
    List<DocumentEntity> findByStudySet_Id(UUID studySetId);
}
