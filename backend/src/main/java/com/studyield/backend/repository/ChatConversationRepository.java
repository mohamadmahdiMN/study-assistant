package com.studyield.backend.repository;

import com.studyield.backend.entity.ChatConversation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ChatConversationRepository extends JpaRepository<ChatConversation, UUID> {
    List<ChatConversation> findByUser_IdOrderByUpdatedAtDesc(UUID userId);
}
