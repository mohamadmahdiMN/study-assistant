package com.studyield.backend.repository;

import com.studyield.backend.entity.UserExamBadge;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface UserExamBadgeRepository extends JpaRepository<UserExamBadge, UUID> {
    List<UserExamBadge> findByUser_Id(UUID userId);
}
