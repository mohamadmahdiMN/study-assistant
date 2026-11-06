package com.studyield.backend.repository;

import com.studyield.backend.entity.ProblemBookmark;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProblemBookmarkRepository extends JpaRepository<ProblemBookmark, UUID> {
    List<ProblemBookmark> findByUser_IdOrderByCreatedAtDesc(UUID userId);
    Optional<ProblemBookmark> findByUser_IdAndSession_Id(UUID userId, UUID sessionId);
}
