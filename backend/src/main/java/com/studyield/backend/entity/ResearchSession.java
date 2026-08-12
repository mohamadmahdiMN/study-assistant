package com.studyield.backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "research_sessions")
public class ResearchSession {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private String query;

    @Column(columnDefinition = "TEXT")
    private String resultsJson;

    @Column(columnDefinition = "TEXT")
    private String synthesizedReport;

    private LocalDateTime createdAt;

    public ResearchSession() {}

    public ResearchSession(UUID id, User user, String query, String resultsJson, String synthesizedReport, LocalDateTime createdAt) {
        this.id = id;
        this.user = user;
        this.query = query;
        this.resultsJson = resultsJson;
        this.synthesizedReport = synthesizedReport;
        this.createdAt = createdAt;
    }

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getQuery() { return query; }
    public void setQuery(String query) { this.query = query; }
    public String getResultsJson() { return resultsJson; }
    public void setResultsJson(String resultsJson) { this.resultsJson = resultsJson; }
    public String getSynthesizedReport() { return synthesizedReport; }
    public void setSynthesizedReport(String synthesizedReport) { this.synthesizedReport = synthesizedReport; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private UUID id;
        private User user;
        private String query;
        private String resultsJson;
        private String synthesizedReport;
        private LocalDateTime createdAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder user(User user) { this.user = user; return this; }
        public Builder query(String query) { this.query = query; return this; }
        public Builder resultsJson(String resultsJson) { this.resultsJson = resultsJson; return this; }
        public Builder synthesizedReport(String synthesizedReport) { this.synthesizedReport = synthesizedReport; return this; }
        public Builder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }

        public ResearchSession build() {
            return new ResearchSession(id, user, query, resultsJson, synthesizedReport, createdAt);
        }
    }
}
