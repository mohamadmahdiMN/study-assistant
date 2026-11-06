package com.studyield.backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "chat_messages")
public class ChatMessage {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conversation_id", nullable = false)
    private ChatConversation conversation;

    @Column(nullable = false)
    private String role = "user";

    @Column(columnDefinition = "TEXT", nullable = false)
    private String content = "";

    private LocalDateTime createdAt;

    public ChatMessage() {}

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public ChatConversation getConversation() { return conversation; }
    public void setConversation(ChatConversation conversation) { this.conversation = conversation; }

    @Transient
    public UUID getConversationId() { return conversation != null ? conversation.getId() : null; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    @Transient
    public List<Map<String, Object>> getCitations() { return Collections.emptyList(); }

    @Transient
    public Map<String, Object> getMetadata() { return Collections.emptyMap(); }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private ChatConversation conversation;
        private String role = "user";
        private String content = "";

        public Builder conversation(ChatConversation conversation) { this.conversation = conversation; return this; }
        public Builder role(String role) { this.role = role; return this; }
        public Builder content(String content) { this.content = content; return this; }

        public ChatMessage build() {
            ChatMessage m = new ChatMessage();
            m.conversation = conversation;
            m.role = role;
            m.content = content;
            return m;
        }
    }
}
