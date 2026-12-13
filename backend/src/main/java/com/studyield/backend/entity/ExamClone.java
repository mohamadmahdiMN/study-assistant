package com.studyield.backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "exam_clones")
public class ExamClone {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnore
    private User user;

    @Column(nullable = false)
    private String title;

    private String targetExam;

    @Column(columnDefinition = "TEXT")
    private String description;

    private Integer timeLimitMinutes = 60;
    private Integer totalQuestions = 0;
    private String difficultyLevel = "medium";

    @Column(length = org.hibernate.Length.LONG32)
    private String fullExamStructureJson;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public ExamClone() {}

    public ExamClone(UUID id, User user, String title, String targetExam, String description, Integer timeLimitMinutes, Integer totalQuestions, String difficultyLevel, String fullExamStructureJson, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.user = user;
        this.title = title;
        this.targetExam = targetExam;
        this.description = description;
        this.timeLimitMinutes = timeLimitMinutes != null ? timeLimitMinutes : 60;
        this.totalQuestions = totalQuestions != null ? totalQuestions : 0;
        this.difficultyLevel = difficultyLevel != null ? difficultyLevel : "medium";
        this.fullExamStructureJson = fullExamStructureJson;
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
    public String getTargetExam() { return targetExam; }
    public void setTargetExam(String targetExam) { this.targetExam = targetExam; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getTimeLimitMinutes() { return timeLimitMinutes; }
    public void setTimeLimitMinutes(Integer timeLimitMinutes) { this.timeLimitMinutes = timeLimitMinutes; }
    public Integer getTotalQuestions() { return totalQuestions; }
    public void setTotalQuestions(Integer totalQuestions) { this.totalQuestions = totalQuestions; }
    public String getDifficultyLevel() { return difficultyLevel; }
    public void setDifficultyLevel(String difficultyLevel) { this.difficultyLevel = difficultyLevel; }
    public String getFullExamStructureJson() { return fullExamStructureJson; }
    public void setFullExamStructureJson(String fullExamStructureJson) { this.fullExamStructureJson = fullExamStructureJson; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    @jakarta.persistence.Transient
    public String getUserId() { return user != null && user.getId() != null ? user.getId().toString() : null; }
    @jakarta.persistence.Transient
    public String getSubject() { return targetExam; }
    @jakarta.persistence.Transient
    public String getStatus() { return "completed"; }
    @jakarta.persistence.Transient
    public int getGeneratedQuestionCount() { return totalQuestions != null ? totalQuestions : 0; }
    @jakarta.persistence.Transient
    public int getOriginalQuestionCount() { return 0; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private UUID id;
        private User user;
        private String title;
        private String targetExam;
        private String description;
        private Integer timeLimitMinutes = 60;
        private Integer totalQuestions = 0;
        private String difficultyLevel = "medium";
        private String fullExamStructureJson;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder user(User user) { this.user = user; return this; }
        public Builder title(String title) { this.title = title; return this; }
        public Builder targetExam(String targetExam) { this.targetExam = targetExam; return this; }
        public Builder description(String description) { this.description = description; return this; }
        public Builder timeLimitMinutes(Integer timeLimitMinutes) { this.timeLimitMinutes = timeLimitMinutes; return this; }
        public Builder totalQuestions(Integer totalQuestions) { this.totalQuestions = totalQuestions; return this; }
        public Builder difficultyLevel(String difficultyLevel) { this.difficultyLevel = difficultyLevel; return this; }
        public Builder fullExamStructureJson(String fullExamStructureJson) { this.fullExamStructureJson = fullExamStructureJson; return this; }
        public Builder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public ExamClone build() {
            return new ExamClone(id, user, title, targetExam, description, timeLimitMinutes, totalQuestions, difficultyLevel, fullExamStructureJson, createdAt, updatedAt);
        }
    }
}
