package com.studyield.backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "blog_posts")
public class BlogPost {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(nullable = false)
    private String title;

    @Column(length = org.hibernate.Length.LONG32, nullable = false)
    private String content;

    @Column(columnDefinition = "TEXT")
    private String summary;

    private String authorName;

    @Column(columnDefinition = "TEXT")
    private String authorAvatar;

    private String category;

    @Column(columnDefinition = "TEXT")
    private String coverImageUrl;

    private Integer readTimeMinutes = 5;
    private Integer views = 0;
    private String status = "published";

    private LocalDateTime publishedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public BlogPost() {}

    public BlogPost(UUID id, String slug, String title, String content, String summary, String authorName, String authorAvatar, String category, String coverImageUrl, Integer readTimeMinutes, Integer views, String status, LocalDateTime publishedAt, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.slug = slug;
        this.title = title;
        this.content = content;
        this.summary = summary;
        this.authorName = authorName;
        this.authorAvatar = authorAvatar;
        this.category = category;
        this.coverImageUrl = coverImageUrl;
        this.readTimeMinutes = readTimeMinutes != null ? readTimeMinutes : 5;
        this.views = views != null ? views : 0;
        this.status = status != null ? status : "published";
        this.publishedAt = publishedAt;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (publishedAt == null) publishedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getAuthorName() { return authorName; }
    public void setAuthorName(String authorName) { this.authorName = authorName; }
    public String getAuthorAvatar() { return authorAvatar; }
    public void setAuthorAvatar(String authorAvatar) { this.authorAvatar = authorAvatar; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getCoverImageUrl() { return coverImageUrl; }
    public void setCoverImageUrl(String coverImageUrl) { this.coverImageUrl = coverImageUrl; }
    public Integer getReadTimeMinutes() { return readTimeMinutes; }
    public void setReadTimeMinutes(Integer readTimeMinutes) { this.readTimeMinutes = readTimeMinutes; }
    public Integer getViews() { return views; }
    public void setViews(Integer views) { this.views = views; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
    public void setPublishedAt(LocalDateTime publishedAt) { this.publishedAt = publishedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private UUID id;
        private String slug;
        private String title;
        private String content;
        private String summary;
        private String authorName;
        private String authorAvatar;
        private String category;
        private String coverImageUrl;
        private Integer readTimeMinutes = 5;
        private Integer views = 0;
        private String status = "published";
        private LocalDateTime publishedAt;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder slug(String slug) { this.slug = slug; return this; }
        public Builder title(String title) { this.title = title; return this; }
        public Builder content(String content) { this.content = content; return this; }
        public Builder summary(String summary) { this.summary = summary; return this; }
        public Builder authorName(String authorName) { this.authorName = authorName; return this; }
        public Builder authorAvatar(String authorAvatar) { this.authorAvatar = authorAvatar; return this; }
        public Builder category(String category) { this.category = category; return this; }
        public Builder coverImageUrl(String coverImageUrl) { this.coverImageUrl = coverImageUrl; return this; }
        public Builder readTimeMinutes(Integer readTimeMinutes) { this.readTimeMinutes = readTimeMinutes; return this; }
        public Builder views(Integer views) { this.views = views; return this; }
        public Builder status(String status) { this.status = status; return this; }
        public Builder publishedAt(LocalDateTime publishedAt) { this.publishedAt = publishedAt; return this; }
        public Builder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public BlogPost build() {
            return new BlogPost(id, slug, title, content, summary, authorName, authorAvatar, category, coverImageUrl, readTimeMinutes, views, status, publishedAt, createdAt, updatedAt);
        }
    }
}
