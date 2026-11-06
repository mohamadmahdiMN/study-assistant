package com.studyield.backend.repository;

import com.studyield.backend.entity.BlogRating;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BlogRatingRepository extends JpaRepository<BlogRating, UUID> {
    List<BlogRating> findByPostId(UUID postId);
    Optional<BlogRating> findByPostIdAndUser_Id(UUID postId, UUID userId);
}
