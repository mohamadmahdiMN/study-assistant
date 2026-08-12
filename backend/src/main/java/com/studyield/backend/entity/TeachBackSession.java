package com.studyield.backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "teach_back_sessions")
public class TeachBackSession {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private String topic;

    @Column(columnDefinition = "TEXT")
    private String userExplanation;

    @Column(columnDefinition = "TEXT")
    private String evaluationJson;

    private String status = "in_progress";
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public TeachBackSession() {}

    public TeachBackSession(UUID id, User user, String topic, String userExplanation, String evaluationJson, String status, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.user = user;
        this.topic = topic;
        this.userExplanation = userExplanation;
        this.evaluationJson = evaluationJson;
        this.status = status != null ? status : "in_progress";
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public String getUserExplanation() { return userExplanation; }
    public void setUserExplanation(String userExplanation) { this.userExplanation = userExplanation; }
    public String getEvaluationJson() { return evaluationJson; }
    public void setEvaluationJson(String evaluationJson) { this.evaluationJson = evaluationJson; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private UUID id;
        private User user;
        private String topic;
        private String userExplanation;
        private String evaluationJson;
        private String status = "in_progress";
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder user(User user) { this.user = user; return this; }
        public Builder topic(String topic) { this.topic = topic; return this; }
        public Builder userExplanation(String userExplanation) { this.userExplanation = userExplanation; return this; }
        public Builder evaluationJson(String evaluationJson) { this.evaluationJson = evaluationJson; return this; }
        public Builder status(String status) { this.status = status; return this; }
        public Builder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public TeachBackSession build() {
            return new TeachBackSession(id, user, topic, userExplanation, evaluationJson, status, createdAt, updatedAt);
        }
    }
}
