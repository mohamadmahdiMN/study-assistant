package com.studyield.backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "quiz_attempts")
public class QuizAttempt {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnore
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quiz_id", nullable = false)
    @JsonIgnore
    private Quiz quiz;

    private Double scorePercentage;
    private Integer timeSpent;

    @Column(columnDefinition = "TEXT")
    private String userAnswersJson;

    private LocalDateTime startedAt;
    private LocalDateTime completedAt;

    public QuizAttempt() {}

    public QuizAttempt(UUID id, User user, Quiz quiz, Double scorePercentage, String userAnswersJson, LocalDateTime startedAt, LocalDateTime completedAt) {
        this.id = id;
        this.user = user;
        this.quiz = quiz;
        this.scorePercentage = scorePercentage;
        this.userAnswersJson = userAnswersJson;
        this.startedAt = startedAt;
        this.completedAt = completedAt;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public Quiz getQuiz() { return quiz; }
    public void setQuiz(Quiz quiz) { this.quiz = quiz; }
    public Double getScorePercentage() { return scorePercentage; }
    public void setScorePercentage(Double scorePercentage) { this.scorePercentage = scorePercentage; }
    public String getUserAnswersJson() { return userAnswersJson; }
    public void setUserAnswersJson(String userAnswersJson) { this.userAnswersJson = userAnswersJson; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
    @jakarta.persistence.Transient
    public String getUserId() { return user != null && user.getId() != null ? user.getId().toString() : null; }
    @jakarta.persistence.Transient
    public String getQuizId() { return quiz != null && quiz.getId() != null ? quiz.getId().toString() : null; }
    @jakarta.persistence.Transient
    public double getScore() { return scorePercentage != null ? scorePercentage : 0.0; }
    /** Set by QuizService on submit so the client can render "8/10". */
    @jakarta.persistence.Transient
    public Integer getTotalQuestions() { return totalQuestionsOverride; }
    @jakarta.persistence.Transient
    public void setTotalQuestions(Integer totalQuestions) { this.totalQuestionsOverride = totalQuestions; }
    private Integer totalQuestionsOverride;
    @jakarta.persistence.Transient
    public int getTimeSpent() { return timeSpent != null ? timeSpent : 0; }
    public void setTimeSpent(Integer timeSpent) { this.timeSpent = timeSpent; }
    @jakarta.persistence.Transient
    public LocalDateTime getCreatedAt() { return startedAt; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private UUID id;
        private User user;
        private Quiz quiz;
        private Double scorePercentage;
        private String userAnswersJson;
        private LocalDateTime startedAt;
        private LocalDateTime completedAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder user(User user) { this.user = user; return this; }
        public Builder quiz(Quiz quiz) { this.quiz = quiz; return this; }
        public Builder scorePercentage(Double scorePercentage) { this.scorePercentage = scorePercentage; return this; }
        public Builder userAnswersJson(String userAnswersJson) { this.userAnswersJson = userAnswersJson; return this; }
        public Builder startedAt(LocalDateTime startedAt) { this.startedAt = startedAt; return this; }
        public Builder completedAt(LocalDateTime completedAt) { this.completedAt = completedAt; return this; }

        public QuizAttempt build() {
            return new QuizAttempt(id, user, quiz, scorePercentage, userAnswersJson, startedAt, completedAt);
        }
    }
}
