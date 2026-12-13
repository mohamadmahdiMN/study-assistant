package com.studyield.backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "problem_solving_sessions")
public class ProblemSolvingSession {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    public Integer hintCount;
    @com.fasterxml.jackson.annotation.JsonIgnore @Column(length = org.hibernate.Length.LONG32)
    public String messagesJson;
    @com.fasterxml.jackson.annotation.JsonIgnore @Column(length = org.hibernate.Length.LONG32)
    public String practiceJson;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @com.fasterxml.jackson.annotation.JsonIgnore
    private User user;

    @Column(nullable = false)
    private String subject;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String problemInput;

    @Column(columnDefinition = "TEXT")
    private String solutionOutputJson;

    private String mode = "single";
    private LocalDateTime createdAt;

    public ProblemSolvingSession() {}

    public ProblemSolvingSession(UUID id, User user, String subject, String problemInput, String solutionOutputJson, String mode, LocalDateTime createdAt) {
        this.id = id;
        this.user = user;
        this.subject = subject;
        this.problemInput = problemInput;
        this.solutionOutputJson = solutionOutputJson;
        this.mode = mode != null ? mode : "single";
        this.createdAt = createdAt;
    }

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getProblemInput() { return problemInput; }
    public void setProblemInput(String problemInput) { this.problemInput = problemInput; }
    public String getSolutionOutputJson() { return solutionOutputJson; }
    public void setSolutionOutputJson(String solutionOutputJson) { this.solutionOutputJson = solutionOutputJson; }
    public String getMode() { return mode; }
    public void setMode(String mode) { this.mode = mode; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public String getProblem() { return problemInput; }
    public String getStatus() { return solutionOutputJson == null ? "pending" : "completed"; }
    public Boolean getIsCorrect() { return null; }
    public String getFinalAnswer() { return solution().path("finalAnswer").asText(""); }
    public java.util.Map<String, String> getSolutionResult() {
        StringBuilder output = new StringBuilder();
        int index = 1;
        for (var step : solution().path("steps")) {
            output.append("Step ").append(index++).append(": ").append(step.path("title").asText())
                    .append('\n').append(step.path("explanation").asText()).append("\n\n");
        }
        return java.util.Map.of("output", output.toString().trim());
    }

    private com.fasterxml.jackson.databind.JsonNode solution() {
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper().readTree(solutionOutputJson == null ? "{}" : solutionOutputJson);
        } catch (com.fasterxml.jackson.core.JsonProcessingException error) {
            return com.fasterxml.jackson.databind.node.MissingNode.getInstance();
        }
    }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private UUID id;
        private User user;
        private String subject;
        private String problemInput;
        private String solutionOutputJson;
        private String mode = "single";
        private LocalDateTime createdAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder user(User user) { this.user = user; return this; }
        public Builder subject(String subject) { this.subject = subject; return this; }
        public Builder problemInput(String problemInput) { this.problemInput = problemInput; return this; }
        public Builder solutionOutputJson(String solutionOutputJson) { this.solutionOutputJson = solutionOutputJson; return this; }
        public Builder mode(String mode) { this.mode = mode; return this; }
        public Builder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }

        public ProblemSolvingSession build() {
            return new ProblemSolvingSession(id, user, subject, problemInput, solutionOutputJson, mode, createdAt);
        }
    }
}
