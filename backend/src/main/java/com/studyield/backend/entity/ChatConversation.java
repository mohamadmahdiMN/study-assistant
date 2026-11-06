package com.studyield.backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "chat_conversations")
public class ChatConversation {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private String title = "New conversation";

    @JsonIgnore
    @Column(columnDefinition = "TEXT")
    private String knowledgeBaseIdsJson = "[]";

    @Transient
    private List<String> knowledgeBaseIds;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public ChatConversation() {}

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (title == null || title.isBlank()) {
            title = "New conversation";
        }
        syncKnowledgeBaseIdsToJson();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
        syncKnowledgeBaseIdsToJson();
    }

    @PostLoad
    protected void onLoad() {
        parseKnowledgeBaseIdsFromJson();
    }

    private void parseKnowledgeBaseIdsFromJson() {
        try {
            if (knowledgeBaseIdsJson != null && !knowledgeBaseIdsJson.isBlank()) {
                List<String> parsed = MAPPER.readValue(knowledgeBaseIdsJson,
                        MAPPER.getTypeFactory().constructCollectionType(List.class, String.class));
                knowledgeBaseIds = parsed != null ? parsed : new ArrayList<>();
                return;
            }
        } catch (Exception ignored) {
            // fall through to empty list
        }
        knowledgeBaseIds = new ArrayList<>();
    }

    private void syncKnowledgeBaseIdsToJson() {
        try {
            knowledgeBaseIdsJson = MAPPER.writeValueAsString(knowledgeBaseIds != null ? knowledgeBaseIds : new ArrayList<>());
        } catch (Exception ignored) {
            knowledgeBaseIdsJson = "[]";
        }
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    @Transient
    public UUID getUserId() { return user != null ? user.getId() : null; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public List<String> getKnowledgeBaseIds() {
        if (knowledgeBaseIds == null) {
            parseKnowledgeBaseIdsFromJson();
        }
        return knowledgeBaseIds;
    }
    public void setKnowledgeBaseIds(List<String> knowledgeBaseIds) {
        this.knowledgeBaseIds = knowledgeBaseIds != null ? knowledgeBaseIds : new ArrayList<>();
        syncKnowledgeBaseIdsToJson();
    }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private User user;
        private String title;
        private List<String> knowledgeBaseIds;

        public Builder user(User user) { this.user = user; return this; }
        public Builder title(String title) { this.title = title; return this; }
        public Builder knowledgeBaseIds(List<String> knowledgeBaseIds) { this.knowledgeBaseIds = knowledgeBaseIds; return this; }

        public ChatConversation build() {
            ChatConversation c = new ChatConversation();
            c.user = user;
            c.title = title;
            c.knowledgeBaseIds = knowledgeBaseIds != null ? knowledgeBaseIds : new ArrayList<>();
            return c;
        }
    }
}
