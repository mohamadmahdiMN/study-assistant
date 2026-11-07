package com.studyield.backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "quizzes")
public class Quiz {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnore
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "study_set_id")
    @JsonIgnore
    private StudySet studySet;

    @OneToMany(mappedBy = "quiz", cascade = CascadeType.REMOVE)
    @JsonIgnore
    private java.util.List<QuizQuestion> questions = new java.util.ArrayList<>();

    @OneToMany(mappedBy = "quiz", cascade = CascadeType.REMOVE)
    @JsonIgnore
    private java.util.List<QuizAttempt> attempts = new java.util.ArrayList<>();

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    private Integer timeLimitMinutes = 15;
    private Boolean isAiGenerated = false;
    private LocalDateTime createdAt;

    public Quiz() {}

    public Quiz(UUID id, User user, StudySet studySet, String title, String description, Integer timeLimitMinutes, Boolean isAiGenerated, LocalDateTime createdAt) {
        this.id = id;
        this.user = user;
        this.studySet = studySet;
        this.title = title;
        this.description = description;
        this.timeLimitMinutes = timeLimitMinutes != null ? timeLimitMinutes : 15;
        this.isAiGenerated = isAiGenerated != null ? isAiGenerated : false;
        this.createdAt = createdAt;
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public StudySet getStudySet() { return studySet; }
    public void setStudySet(StudySet studySet) { this.studySet = studySet; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getTimeLimitMinutes() { return timeLimitMinutes; }
    public void setTimeLimitMinutes(Integer timeLimitMinutes) { this.timeLimitMinutes = timeLimitMinutes; }
    public Boolean getIsAiGenerated() { return isAiGenerated; }
    public Boolean isAiGenerated() { return isAiGenerated; }
    public void setIsAiGenerated(Boolean isAiGenerated) { this.isAiGenerated = isAiGenerated; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    @jakarta.persistence.Transient
    public String getUserId() { return user != null && user.getId() != null ? user.getId().toString() : null; }
    @jakarta.persistence.Transient
    public String getStudySetId() { return studySet != null && studySet.getId() != null ? studySet.getId().toString() : null; }
    /** Set by QuizService after questions are generated so clients can show "10 questions". */
    @jakarta.persistence.Transient
    public int getQuestionCount() { return questionCountOverride != null ? questionCountOverride : questions.size(); }
    @jakarta.persistence.Transient
    public void setQuestionCount(Integer questionCount) { this.questionCountOverride = questionCount; }
    private Integer questionCountOverride;
    @jakarta.persistence.Transient
    public Integer getTimeLimit() { return timeLimitMinutes; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private UUID id;
        private User user;
        private StudySet studySet;
        private String title;
        private String description;
        private Integer timeLimitMinutes = 15;
        private Boolean isAiGenerated = false;
        private LocalDateTime createdAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder user(User user) { this.user = user; return this; }
        public Builder studySet(StudySet studySet) { this.studySet = studySet; return this; }
        public Builder title(String title) { this.title = title; return this; }
        public Builder description(String description) { this.description = description; return this; }
        public Builder timeLimitMinutes(Integer timeLimitMinutes) { this.timeLimitMinutes = timeLimitMinutes; return this; }
        public Builder isAiGenerated(Boolean isAiGenerated) { this.isAiGenerated = isAiGenerated; return this; }
        public Builder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }

        public Quiz build() {
            return new Quiz(id, user, studySet, title, description, timeLimitMinutes, isAiGenerated, createdAt);
        }
    }
}
