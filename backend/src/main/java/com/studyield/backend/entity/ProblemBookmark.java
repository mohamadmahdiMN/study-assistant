package com.studyield.backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "problem_bookmarks")
public class ProblemBookmark {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    private ProblemSolvingSession session;

    @Column(columnDefinition = "TEXT")
    private String tagsJson = "[]";

    @Column(columnDefinition = "TEXT")
    private String notes;

    private LocalDateTime createdAt;

    public ProblemBookmark() {}

    public ProblemBookmark(UUID id, User user, ProblemSolvingSession session, String tagsJson, String notes, LocalDateTime createdAt) {
        this.id = id;
        this.user = user;
        this.session = session;
        this.tagsJson = tagsJson != null ? tagsJson : "[]";
        this.notes = notes;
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
    public ProblemSolvingSession getSession() { return session; }
    public void setSession(ProblemSolvingSession session) { this.session = session; }
    public String getTagsJson() { return tagsJson; }
    public void setTagsJson(String tagsJson) { this.tagsJson = tagsJson; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private UUID id;
        private User user;
        private ProblemSolvingSession session;
        private String tagsJson = "[]";
        private String notes;
        private LocalDateTime createdAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder user(User user) { this.user = user; return this; }
        public Builder session(ProblemSolvingSession session) { this.session = session; return this; }
        public Builder tagsJson(String tagsJson) { this.tagsJson = tagsJson; return this; }
        public Builder notes(String notes) { this.notes = notes; return this; }
        public Builder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }

        public ProblemBookmark build() {
            return new ProblemBookmark(id, user, session, tagsJson, notes, createdAt);
        }
    }
}
