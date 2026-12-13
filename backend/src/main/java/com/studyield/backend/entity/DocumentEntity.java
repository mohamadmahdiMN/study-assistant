package com.studyield.backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "documents")
public class DocumentEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(length = org.hibernate.Length.LONG32) @com.fasterxml.jackson.annotation.JsonIgnore
    public byte[] original;
    public String sourceKind;
    public Integer flashcardsGenerated;
    public String getType() { return sourceKind; }
    public String getTitle() { return filename; }
    public String getMimeType() { return fileType; }
    public String getFileName() { return originalFilename; }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "study_set_id")
    private StudySet studySet;

    @Column(nullable = false)
    private String filename;

    private String originalFilename;
    private String fileType;
    private Long fileSize;
    private String storagePath;
    private String status = "pending";

    @Column(columnDefinition = "TEXT")
    private String extractedText;

    @Column(length = org.hibernate.Length.LONG32)
    private String structuredDataJson;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public DocumentEntity() {}

    public DocumentEntity(UUID id, User user, String filename, String originalFilename, String fileType, Long fileSize, String storagePath, String status, String extractedText, String structuredDataJson, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.user = user;
        this.filename = filename;
        this.originalFilename = originalFilename;
        this.fileType = fileType;
        this.fileSize = fileSize;
        this.storagePath = storagePath;
        this.status = status != null ? status : "pending";
        this.extractedText = extractedText;
        this.structuredDataJson = structuredDataJson;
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
    @com.fasterxml.jackson.annotation.JsonIgnore
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    @com.fasterxml.jackson.annotation.JsonIgnore
    public StudySet getStudySet() { return studySet; }
    public void setStudySet(StudySet studySet) { this.studySet = studySet; }
    public String getStudySetId() { return studySet != null ? studySet.getId().toString() : null; }
    public String getFilename() { return filename; }
    public void setFilename(String filename) { this.filename = filename; }
    public String getOriginalFilename() { return originalFilename; }
    public void setOriginalFilename(String originalFilename) { this.originalFilename = originalFilename; }
    public String getFileType() { return fileType; }
    public void setFileType(String fileType) { this.fileType = fileType; }
    public Long getFileSize() { return fileSize; }
    public void setFileSize(Long fileSize) { this.fileSize = fileSize; }
    public String getStoragePath() { return storagePath; }
    public void setStoragePath(String storagePath) { this.storagePath = storagePath; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getExtractedText() { return extractedText; }
    public void setExtractedText(String extractedText) { this.extractedText = extractedText; }
    public String getStructuredDataJson() { return structuredDataJson; }
    public void setStructuredDataJson(String structuredDataJson) { this.structuredDataJson = structuredDataJson; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private UUID id;
        private User user;
        private String filename;
        private String originalFilename;
        private String fileType;
        private Long fileSize;
        private String storagePath;
        private String status = "pending";
        private String extractedText;
        private String structuredDataJson;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder user(User user) { this.user = user; return this; }
        public Builder filename(String filename) { this.filename = filename; return this; }
        public Builder originalFilename(String originalFilename) { this.originalFilename = originalFilename; return this; }
        public Builder fileType(String fileType) { this.fileType = fileType; return this; }
        public Builder fileSize(Long fileSize) { this.fileSize = fileSize; return this; }
        public Builder storagePath(String storagePath) { this.storagePath = storagePath; return this; }
        public Builder status(String status) { this.status = status; return this; }
        public Builder extractedText(String extractedText) { this.extractedText = extractedText; return this; }
        public Builder structuredDataJson(String structuredDataJson) { this.structuredDataJson = structuredDataJson; return this; }
        public Builder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public DocumentEntity build() {
            return new DocumentEntity(id, user, filename, originalFilename, fileType, fileSize, storagePath, status, extractedText, structuredDataJson, createdAt, updatedAt);
        }
    }
}
