package com.studyield.backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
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
    @JsonIgnore
    private User user;

    @Column(nullable = false)
    private String topic;

    @Column(columnDefinition = "TEXT")
    private String referenceContent;

    @Column(columnDefinition = "TEXT")
    private String userExplanation;

    @Column(columnDefinition = "TEXT")
    private String evaluationJson;

    private String status = "in_progress";
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** Socratic challenge chat history, stored as JSON array [{role, content, timestamp}]. */
    @Column(columnDefinition = "TEXT")
    private String challengeMessagesJson = "[]";

    /** XP awarded when the session is evaluated. */
    private Integer xpAwarded = 0;

    public TeachBackSession() {}

    public TeachBackSession(UUID id, User user, String topic, String referenceContent, String userExplanation, String evaluationJson, String status, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.user = user;
        this.topic = topic;
        this.referenceContent = referenceContent;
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
    public String getReferenceContent() { return referenceContent; }
    public void setReferenceContent(String referenceContent) { this.referenceContent = referenceContent; }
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
    public String getChallengeMessagesJson() { return challengeMessagesJson; }
    public void setChallengeMessagesJson(String challengeMessagesJson) { this.challengeMessagesJson = challengeMessagesJson; }
    public Integer getXpAwarded() { return xpAwarded; }
    public void setXpAwarded(Integer xpAwarded) { this.xpAwarded = xpAwarded; }

    @jakarta.persistence.Transient
    public String getUserId() { return user != null && user.getId() != null ? user.getId().toString() : null; }

    /** Parsed evaluation object the React client renders (score breakdown, lists). */
    @jakarta.persistence.Transient
    public java.util.Map<String, Object> getEvaluation() {
        if (evaluationJson == null || evaluationJson.isBlank()) {
            return null;
        }
        try {
            com.fasterxml.jackson.databind.ObjectMapper m = new com.fasterxml.jackson.databind.ObjectMapper();
            com.fasterxml.jackson.databind.JsonNode n = m.readTree(evaluationJson);
            if (n.isObject()) {
                java.util.Map<String, Object> out = new java.util.LinkedHashMap<>();
                out.put("overallScore", n.path("overallScore").asInt(0));
                for (String dim : new String[]{"accuracy", "clarity", "completeness", "understanding"}) {
                    java.util.Map<String, Object> d = new java.util.LinkedHashMap<>();
                    d.put("score", n.path(dim).path("score").asInt(0));
                    d.put("feedback", n.path(dim).path("feedback").asText(""));
                    out.put(dim, d);
                }
                for (String list : new String[]{"misconceptions", "strengths", "suggestions", "followUpQuestions"}) {
                    java.util.List<String> items = new java.util.ArrayList<>();
                    com.fasterxml.jackson.databind.JsonNode arr = n.path(list);
                    if (arr.isArray()) {
                        arr.forEach(e -> { if (!e.asText("").isBlank()) items.add(e.asText()); });
                    }
                    out.put(list, items);
                }
                return out;
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    /** Challenge chat history as [{role, content, timestamp}] — empty list, never null. */
    @jakarta.persistence.Transient
    public java.util.List<java.util.Map<String, Object>> getChallengeMessages() {
        java.util.List<java.util.Map<String, Object>> out = new java.util.ArrayList<>();
        if (challengeMessagesJson == null || challengeMessagesJson.isBlank()) {
            return out;
        }
        try {
            com.fasterxml.jackson.databind.ObjectMapper m = new com.fasterxml.jackson.databind.ObjectMapper();
            com.fasterxml.jackson.databind.JsonNode n = m.readTree(challengeMessagesJson);
            if (n.isArray()) {
                for (com.fasterxml.jackson.databind.JsonNode e : n) {
                    java.util.Map<String, Object> msg = new java.util.LinkedHashMap<>();
                    msg.put("role", e.path("role").asText("ai"));
                    msg.put("content", e.path("content").asText(""));
                    msg.put("timestamp", e.path("timestamp").asText(""));
                    out.add(msg);
                }
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    @jakarta.persistence.Transient
    public String getStudySetId() { return linkedSetId; }
    private String linkedSetId;
    public void setStudySetId(String value) { linkedSetId = value; }
    @jakarta.persistence.Transient
    public String getDifficultyLevel() { return "classmate"; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private UUID id;
        private User user;
        private String topic;
        private String referenceContent;
        private String userExplanation;
        private String evaluationJson;
        private String status = "in_progress";
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder user(User user) { this.user = user; return this; }
        public Builder topic(String topic) { this.topic = topic; return this; }
        public Builder referenceContent(String referenceContent) { this.referenceContent = referenceContent; return this; }
        public Builder userExplanation(String userExplanation) { this.userExplanation = userExplanation; return this; }
        public Builder evaluationJson(String evaluationJson) { this.evaluationJson = evaluationJson; return this; }
        public Builder status(String status) { this.status = status; return this; }
        public Builder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public TeachBackSession build() {
            return new TeachBackSession(id, user, topic, referenceContent, userExplanation, evaluationJson, status, createdAt, updatedAt);
        }
    }
}
