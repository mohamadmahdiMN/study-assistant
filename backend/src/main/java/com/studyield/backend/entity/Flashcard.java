package com.studyield.backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "flashcards")
public class Flashcard {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "study_set_id", nullable = false)
    @JsonIgnore
    private StudySet studySet;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String front;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String back;

    @Column(columnDefinition = "TEXT")
    private String hint;

    private String tagsJson = "[]";
    private int repetitions = 0;
    private double easeFactor = 2.5;
    private int intervalDays = 0;

    private LocalDateTime lastReviewedAt;
    private LocalDateTime nextReviewAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Flashcard() {}

    public Flashcard(UUID id, StudySet studySet, String front, String back, String hint, String tagsJson, int repetitions, double easeFactor, int intervalDays, LocalDateTime lastReviewedAt, LocalDateTime nextReviewAt, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.studySet = studySet;
        this.front = front;
        this.back = back;
        this.hint = hint;
        this.tagsJson = tagsJson != null ? tagsJson : "[]";
        this.repetitions = repetitions;
        this.easeFactor = easeFactor;
        this.intervalDays = intervalDays;
        this.lastReviewedAt = lastReviewedAt;
        this.nextReviewAt = nextReviewAt;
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
    public StudySet getStudySet() { return studySet; }
    public void setStudySet(StudySet studySet) { this.studySet = studySet; }
    public String getFront() { return front; }
    public void setFront(String front) { this.front = front; }
    public String getBack() { return back; }
    public void setBack(String back) { this.back = back; }
    public String getHint() { return hint; }
    public void setHint(String hint) { this.hint = hint; }
    public String getTagsJson() { return tagsJson; }
    public void setTagsJson(String tagsJson) { this.tagsJson = tagsJson; }
    public int getRepetitions() { return repetitions; }
    public void setRepetitions(int repetitions) { this.repetitions = repetitions; }
    public double getEaseFactor() { return easeFactor; }
    public void setEaseFactor(double easeFactor) { this.easeFactor = easeFactor; }
    public int getIntervalDays() { return intervalDays; }
    public void setIntervalDays(int intervalDays) { this.intervalDays = intervalDays; }
    public LocalDateTime getLastReviewedAt() { return lastReviewedAt; }
    public void setLastReviewedAt(LocalDateTime lastReviewedAt) { this.lastReviewedAt = lastReviewedAt; }
    public LocalDateTime getNextReviewAt() { return nextReviewAt; }
    public void setNextReviewAt(LocalDateTime nextReviewAt) { this.nextReviewAt = nextReviewAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    @jakarta.persistence.Transient
    public String getStudySetId() { return studySet != null && studySet.getId() != null ? studySet.getId().toString() : null; }
    @jakarta.persistence.Transient
    public String getNotes() { return hint; }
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
    public int getDifficulty() { return 1; }
    @jakarta.persistence.Transient
    public int getInterval() { return intervalDays; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private UUID id;
        private StudySet studySet;
        private String front;
        private String back;
        private String hint;
        private String tagsJson = "[]";
        private int repetitions = 0;
        private double easeFactor = 2.5;
        private int intervalDays = 0;
        private LocalDateTime lastReviewedAt;
        private LocalDateTime nextReviewAt;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder studySet(StudySet studySet) { this.studySet = studySet; return this; }
        public Builder front(String front) { this.front = front; return this; }
        public Builder back(String back) { this.back = back; return this; }
        public Builder hint(String hint) { this.hint = hint; return this; }
        public Builder tagsJson(String tagsJson) { this.tagsJson = tagsJson; return this; }
        public Builder repetitions(int repetitions) { this.repetitions = repetitions; return this; }
        public Builder easeFactor(double easeFactor) { this.easeFactor = easeFactor; return this; }
        public Builder intervalDays(int intervalDays) { this.intervalDays = intervalDays; return this; }
        public Builder lastReviewedAt(LocalDateTime lastReviewedAt) { this.lastReviewedAt = lastReviewedAt; return this; }
        public Builder nextReviewAt(LocalDateTime nextReviewAt) { this.nextReviewAt = nextReviewAt; return this; }
        public Builder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public Flashcard build() {
            return new Flashcard(id, studySet, front, back, hint, tagsJson, repetitions, easeFactor, intervalDays, lastReviewedAt, nextReviewAt, createdAt, updatedAt);
        }
    }
}
