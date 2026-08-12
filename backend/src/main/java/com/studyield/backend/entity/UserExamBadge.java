package com.studyield.backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "user_exam_badges")
public class UserExamBadge {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    private String badgeType;
    private String badgeName;
    private String iconUrl;
    private LocalDateTime earnedAt;

    public UserExamBadge() {}

    public UserExamBadge(UUID id, User user, String badgeType, String badgeName, String iconUrl, LocalDateTime earnedAt) {
        this.id = id;
        this.user = user;
        this.badgeType = badgeType;
        this.badgeName = badgeName;
        this.iconUrl = iconUrl;
        this.earnedAt = earnedAt;
    }

    @PrePersist
    protected void onCreate() {
        earnedAt = LocalDateTime.now();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getBadgeType() { return badgeType; }
    public void setBadgeType(String badgeType) { this.badgeType = badgeType; }
    public String getBadgeName() { return badgeName; }
    public void setBadgeName(String badgeName) { this.badgeName = badgeName; }
    public String getIconUrl() { return iconUrl; }
    public void setIconUrl(String iconUrl) { this.iconUrl = iconUrl; }
    public LocalDateTime getEarnedAt() { return earnedAt; }
    public void setEarnedAt(LocalDateTime earnedAt) { this.earnedAt = earnedAt; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private UUID id;
        private User user;
        private String badgeType;
        private String badgeName;
        private String iconUrl;
        private LocalDateTime earnedAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder user(User user) { this.user = user; return this; }
        public Builder badgeType(String badgeType) { this.badgeType = badgeType; return this; }
        public Builder badgeName(String badgeName) { this.badgeName = badgeName; return this; }
        public Builder iconUrl(String iconUrl) { this.iconUrl = iconUrl; return this; }
        public Builder earnedAt(LocalDateTime earnedAt) { this.earnedAt = earnedAt; return this; }

        public UserExamBadge build() {
            return new UserExamBadge(id, user, badgeType, badgeName, iconUrl, earnedAt);
        }
    }
}
