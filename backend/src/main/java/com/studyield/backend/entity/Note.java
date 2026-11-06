package com.studyield.backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "notes")
public class Note {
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

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String content;

    private Boolean isPinned = false;
    private String tagsJson = "[]";
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Note() {}

    public Note(UUID id, User user, StudySet studySet, String title, String content, Boolean isPinned, String tagsJson, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.user = user;
        this.studySet = studySet;
        this.title = title;
        this.content = content;
        this.isPinned = isPinned != null ? isPinned : false;
        this.tagsJson = tagsJson != null ? tagsJson : "[]";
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
    public StudySet getStudySet() { return studySet; }
    public void setStudySet(StudySet studySet) { this.studySet = studySet; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public Boolean getIsPinned() { return isPinned; }
    public Boolean isPinned() { return isPinned; }
    public void setIsPinned(Boolean isPinned) { this.isPinned = isPinned; }
    public String getTagsJson() { return tagsJson; }
    public void setTagsJson(String tagsJson) { this.tagsJson = tagsJson; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    @jakarta.persistence.Transient
    public String getStudySetId() { return studySet != null && studySet.getId() != null ? studySet.getId().toString() : null; }
    @jakarta.persistence.Transient
    public java.util.List<String> getTags() {
        try {
            if (tagsJson == null || tagsJson.isBlank()) return java.util.List.of();
            com.fasterxml.jackson.databind.ObjectMapper m = new com.fasterxml.jackson.databind.ObjectMapper();
            com.fasterxml.jackson.databind.JsonNode n = m.readTree(tagsJson);
            if (n.isArray()) {
                java.util.List<String> out = new java.util.ArrayList<>();
                n.forEach(e -> out.add(e.asText()));
                return out;
            }
        } catch (Exception ignored) {
        }
        return java.util.List.of();
    }
    @jakarta.persistence.Transient
    public String getSourceType() { return "manual"; }
    @jakarta.persistence.Transient
    public String getColor() { return null; }
    @jakarta.persistence.Transient
    public String getSummary() { return null; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private UUID id;
        private User user;
        private StudySet studySet;
        private String title;
        private String content;
        private Boolean isPinned = false;
        private String tagsJson = "[]";
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder user(User user) { this.user = user; return this; }
        public Builder studySet(StudySet studySet) { this.studySet = studySet; return this; }
        public Builder title(String title) { this.title = title; return this; }
        public Builder content(String content) { this.content = content; return this; }
        public Builder isPinned(Boolean isPinned) { this.isPinned = isPinned; return this; }
        public Builder tagsJson(String tagsJson) { this.tagsJson = tagsJson; return this; }
        public Builder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public Note build() {
            return new Note(id, user, studySet, title, content, isPinned, tagsJson, createdAt, updatedAt);
        }
    }
}
