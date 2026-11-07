package com.studyield.backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "study_sets")
public class StudySet {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnore
    private User user;

    @OneToMany(mappedBy = "studySet", cascade = CascadeType.REMOVE)
    @JsonIgnore
    private java.util.List<Flashcard> flashcards = new java.util.ArrayList<>();

    @OneToMany(mappedBy = "studySet", cascade = CascadeType.REMOVE)
    @JsonIgnore
    private java.util.List<Note> notes = new java.util.ArrayList<>();

    @OneToMany(mappedBy = "studySet", cascade = CascadeType.REMOVE)
    @JsonIgnore
    private java.util.List<DocumentEntity> documents = new java.util.ArrayList<>();

    @OneToMany(mappedBy = "studySet", cascade = CascadeType.REMOVE)
    @JsonIgnore
    private java.util.List<Quiz> quizzes = new java.util.ArrayList<>();

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    private Boolean isPublic = true;
    private String tagsJson = "[]";
    private String coverImageUrl;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public StudySet() {}

    public StudySet(UUID id, User user, String title, String description, Boolean isPublic, String tagsJson, String coverImageUrl, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.user = user;
        this.title = title;
        this.description = description;
        this.isPublic = isPublic != null ? isPublic : true;
        this.tagsJson = tagsJson != null ? tagsJson : "[]";
        this.coverImageUrl = coverImageUrl;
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
    @JsonIgnore
    public java.util.List<Flashcard> getFlashcards() { return flashcards; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Boolean getIsPublic() { return isPublic; }
    public Boolean isPublic() { return isPublic; }
    public void setIsPublic(Boolean isPublic) { this.isPublic = isPublic; }
    public String getTagsJson() { return tagsJson; }
    public void setTagsJson(String tagsJson) { this.tagsJson = tagsJson; }
    public String getCoverImageUrl() { return coverImageUrl; }
    public void setCoverImageUrl(String coverImageUrl) { this.coverImageUrl = coverImageUrl; }
    @jakarta.persistence.Transient
    public String getUserId() { return user != null && user.getId() != null ? user.getId().toString() : null; }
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
            if (n.isTextual()) return java.util.List.of(n.asText());
        } catch (Exception ignored) {
        }
        return java.util.List.of();
    }
    @jakarta.persistence.Transient
    public int getFlashcardsCount() { return flashcards.size(); }
    @jakarta.persistence.Transient
    public int getDocumentsCount() { return documents.size(); }
    @jakarta.persistence.Transient
    public String getExamDate() { return null; }
    @jakarta.persistence.Transient
    public String getExamSubject() { return null; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private UUID id;
        private User user;
        private String title;
        private String description;
        private Boolean isPublic = true;
        private String tagsJson = "[]";
        private String coverImageUrl;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder user(User user) { this.user = user; return this; }
        public Builder title(String title) { this.title = title; return this; }
        public Builder description(String description) { this.description = description; return this; }
        public Builder isPublic(Boolean isPublic) { this.isPublic = isPublic; return this; }
        public Builder tagsJson(String tagsJson) { this.tagsJson = tagsJson; return this; }
        public Builder coverImageUrl(String coverImageUrl) { this.coverImageUrl = coverImageUrl; return this; }
        public Builder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public StudySet build() {
            return new StudySet(id, user, title, description, isPublic, tagsJson, coverImageUrl, createdAt, updatedAt);
        }
    }
}
