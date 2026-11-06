package com.studyield.backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "learning_paths")
public class LearningPath {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnore
    private User user;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    private String subject;

    @Column(columnDefinition = "TEXT")
    private String modulesJson;

    private Integer progressPercentage = 0;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public LearningPath() {}

    public LearningPath(UUID id, User user, String title, String description, String subject, String modulesJson, Integer progressPercentage, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.user = user;
        this.title = title;
        this.description = description;
        this.subject = subject;
        this.modulesJson = modulesJson;
        this.progressPercentage = progressPercentage != null ? progressPercentage : 0;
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
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getModulesJson() { return modulesJson; }
    public void setModulesJson(String modulesJson) { this.modulesJson = modulesJson; }
    public Integer getProgressPercentage() { return progressPercentage; }
    public void setProgressPercentage(Integer progressPercentage) { this.progressPercentage = progressPercentage; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    @jakarta.persistence.Transient
    public String getUserId() { return user != null && user.getId() != null ? user.getId().toString() : null; }
    @jakarta.persistence.Transient
    public String getDifficulty() { return "beginner"; }
    @jakarta.persistence.Transient
    public int getEstimatedHours() { return 5; }
    @jakarta.persistence.Transient
    public int getProgress() { return progressPercentage != null ? progressPercentage : 0; }
    @jakarta.persistence.Transient
    public java.util.List<java.util.Map<String, Object>> getSteps() {
        try {
            if (modulesJson == null || modulesJson.isBlank()) return java.util.List.of();
            com.fasterxml.jackson.databind.ObjectMapper m = new com.fasterxml.jackson.databind.ObjectMapper();
            com.fasterxml.jackson.databind.JsonNode n = m.readTree(modulesJson);
            com.fasterxml.jackson.databind.JsonNode arr = n.isArray() ? n : null;
            if (arr == null && n.isObject()) {
                for (String key : new String[]{"steps", "modules", "items"}) {
                    if (n.path(key).isArray()) { arr = n.path(key); break; }
                }
            }
            if (arr == null || !arr.isArray()) return java.util.List.of();
            java.util.List<java.util.Map<String, Object>> out = new java.util.ArrayList<>();
            int order = 1;
            for (com.fasterxml.jackson.databind.JsonNode s : arr) {
                java.util.Map<String, Object> step = new java.util.LinkedHashMap<>();
                step.put("id", s.path("id").asText("step-" + order));
                step.put("order", order);
                step.put("title", s.path("title").asText("Step " + order));
                step.put("description", s.path("description").asText(""));
                step.put("type", s.path("type").asText("study"));
                step.put("resourceId", null);
                step.put("resourceType", null);
                step.put("estimatedMinutes", s.path("estimatedMinutes").asInt(60));
                boolean done = s.path("completed").asBoolean(false) || s.path("isCompleted").asBoolean(false);
                step.put("isCompleted", done);
                step.put("completedAt", null);
                out.add(step);
                order++;
            }
            return out;
        } catch (Exception ignored) {
            return java.util.List.of();
        }
    }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private UUID id;
        private User user;
        private String title;
        private String description;
        private String subject;
        private String modulesJson;
        private Integer progressPercentage = 0;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder user(User user) { this.user = user; return this; }
        public Builder title(String title) { this.title = title; return this; }
        public Builder description(String description) { this.description = description; return this; }
        public Builder subject(String subject) { this.subject = subject; return this; }
        public Builder modulesJson(String modulesJson) { this.modulesJson = modulesJson; return this; }
        public Builder progressPercentage(Integer progressPercentage) { this.progressPercentage = progressPercentage; return this; }
        public Builder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public LearningPath build() {
            return new LearningPath(id, user, title, description, subject, modulesJson, progressPercentage, createdAt, updatedAt);
        }
    }
}
