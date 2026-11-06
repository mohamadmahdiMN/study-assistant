package com.studyield.backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "exam_attempts")
public class ExamAttempt {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_clone_id", nullable = false)
    @JsonIgnore
    private ExamClone examClone;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnore
    private User user;

    private Integer scoreObtained;
    private Integer totalPossibleScore;
    private Double percentageScore;

    @Column(columnDefinition = "TEXT")
    private String userAnswersJson;

    private Integer timeTakenSeconds;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;

    public ExamAttempt() {}

    public ExamAttempt(UUID id, ExamClone examClone, User user, Integer scoreObtained, Integer totalPossibleScore, Double percentageScore, String userAnswersJson, Integer timeTakenSeconds, LocalDateTime startedAt, LocalDateTime completedAt) {
        this.id = id;
        this.examClone = examClone;
        this.user = user;
        this.scoreObtained = scoreObtained;
        this.totalPossibleScore = totalPossibleScore;
        this.percentageScore = percentageScore;
        this.userAnswersJson = userAnswersJson;
        this.timeTakenSeconds = timeTakenSeconds;
        this.startedAt = startedAt;
        this.completedAt = completedAt;
    }

    @PrePersist
    protected void onCreate() {
        startedAt = LocalDateTime.now();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public ExamClone getExamClone() { return examClone; }
    public void setExamClone(ExamClone examClone) { this.examClone = examClone; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public Integer getScoreObtained() { return scoreObtained; }
    public void setScoreObtained(Integer scoreObtained) { this.scoreObtained = scoreObtained; }
    public Integer getTotalPossibleScore() { return totalPossibleScore; }
    public void setTotalPossibleScore(Integer totalPossibleScore) { this.totalPossibleScore = totalPossibleScore; }
    public Double getPercentageScore() { return percentageScore; }
    public void setPercentageScore(Double percentageScore) { this.percentageScore = percentageScore; }
    public String getUserAnswersJson() { return userAnswersJson; }
    public void setUserAnswersJson(String userAnswersJson) { this.userAnswersJson = userAnswersJson; }
    public Integer getTimeTakenSeconds() { return timeTakenSeconds; }
    public void setTimeTakenSeconds(Integer timeTakenSeconds) { this.timeTakenSeconds = timeTakenSeconds; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
    @jakarta.persistence.Transient
    public String getUserId() { return user != null && user.getId() != null ? user.getId().toString() : null; }
    @jakarta.persistence.Transient
    public String getExamCloneId() { return examClone != null && examClone.getId() != null ? examClone.getId().toString() : null; }
    @jakarta.persistence.Transient
    public double getScore() { return percentageScore != null ? percentageScore : 0.0; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private UUID id;
        private ExamClone examClone;
        private User user;
        private Integer scoreObtained;
        private Integer totalPossibleScore;
        private Double percentageScore;
        private String userAnswersJson;
        private Integer timeTakenSeconds;
        private LocalDateTime startedAt;
        private LocalDateTime completedAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder examClone(ExamClone examClone) { this.examClone = examClone; return this; }
        public Builder user(User user) { this.user = user; return this; }
        public Builder scoreObtained(Integer scoreObtained) { this.scoreObtained = scoreObtained; return this; }
        public Builder totalPossibleScore(Integer totalPossibleScore) { this.totalPossibleScore = totalPossibleScore; return this; }
        public Builder percentageScore(Double percentageScore) { this.percentageScore = percentageScore; return this; }
        public Builder userAnswersJson(String userAnswersJson) { this.userAnswersJson = userAnswersJson; return this; }
        public Builder timeTakenSeconds(Integer timeTakenSeconds) { this.timeTakenSeconds = timeTakenSeconds; return this; }
        public Builder startedAt(LocalDateTime startedAt) { this.startedAt = startedAt; return this; }
        public Builder completedAt(LocalDateTime completedAt) { this.completedAt = completedAt; return this; }

        public ExamAttempt build() {
            return new ExamAttempt(id, examClone, user, scoreObtained, totalPossibleScore, percentageScore, userAnswersJson, timeTakenSeconds, startedAt, completedAt);
        }
    }
}
