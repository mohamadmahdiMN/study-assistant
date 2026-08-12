package com.studyield.backend.repository;

import com.studyield.backend.entity.BlogComment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface BlogCommentRepository extends JpaRepository<BlogComment, UUID> {
    List<BlogComment> findByPostIdOrderByCreatedAtDesc(UUID postId);
}
