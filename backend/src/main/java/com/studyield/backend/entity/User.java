package com.studyield.backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @JsonIgnore public String tokenVersion;
    @JsonIgnore public java.time.LocalDate lastStudied;
    @JsonIgnore public Integer todayXp;

    public void studied(int points) {
        var today = java.time.LocalDate.now();
        if (!today.equals(lastStudied)) {
            streakCount = today.minusDays(1).equals(lastStudied) ? streakCount+1 : 1;
            todayXp = 0;
            lastStudied = today;
        }
        todayXp = java.util.Objects.requireNonNullElse(todayXp,0)+points;
        xpPoints = java.util.Objects.requireNonNullElse(xpPoints,0)+points;
        int[] levels = {0,100,300,600,1000,1500,2200,3000,4000,5500,7500,10000};
        level = 0;
        while (level+1<levels.length && xpPoints>=levels[level+1]) level++;
    }
    public int dailyXp() {
        return java.time.LocalDate.now().equals(lastStudied) ? java.util.Objects.requireNonNullElse(todayXp,0) : 0;
    }
    @JsonIgnore public String resetHash;
    @JsonIgnore public String verifyHash;
    @JsonIgnore public LocalDateTime resetExpires;
    @JsonIgnore public LocalDateTime verifyExpires;

    @Column(nullable = false, unique = true)
    private String email;
    @JsonIgnore
    private String password;

    @Column(nullable = false)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String avatarUrl;

    private String role = "user";
    @Column(columnDefinition = "TEXT")
    @JsonIgnore
    private String preferencesJson;
    @JsonIgnore
    private String googleId;
    @JsonIgnore
    private String appleId;
    private boolean emailVerified = false;

    @Column(columnDefinition = "TEXT")
    private String bio;

    private String institution;
    private String targetExam;
    private LocalDateTime examDate;
    private Integer streakCount = 0;
    private Integer xpPoints = 0;
    private Integer level = 1;
    private Boolean profileCompleted = true;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime lastLoginAt;

    public User() {}

    public User(UUID id, String email, String password, String name, String avatarUrl, String role, String googleId, String appleId, boolean emailVerified, String bio, String institution, String targetExam, LocalDateTime examDate, Integer streakCount, Integer xpPoints, Integer level, Boolean profileCompleted, LocalDateTime createdAt, LocalDateTime updatedAt, LocalDateTime lastLoginAt) {
        this.id = id;
        this.email = email;
        this.password = password;
        this.name = name;
        this.avatarUrl = avatarUrl;
        this.role = role != null ? role : "user";
        this.googleId = googleId;
        this.appleId = appleId;
        this.emailVerified = emailVerified;
        this.bio = bio;
        this.institution = institution;
        this.targetExam = targetExam;
        this.examDate = examDate;
        this.streakCount = streakCount != null ? streakCount : 0;
        this.xpPoints = xpPoints != null ? xpPoints : 0;
        this.level = level != null ? level : 1;
        this.profileCompleted = profileCompleted != null ? profileCompleted : true;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.lastLoginAt = lastLoginAt;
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
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }
    public String getPreferencesJson() { return preferencesJson; }
    public void setPreferencesJson(String value) { preferencesJson = value; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getGoogleId() { return googleId; }
    public void setGoogleId(String googleId) { this.googleId = googleId; }
    public String getAppleId() { return appleId; }
    public void setAppleId(String appleId) { this.appleId = appleId; }
    public boolean isEmailVerified() { return emailVerified; }
    public boolean getEmailVerified() { return emailVerified; }
    public void setEmailVerified(boolean emailVerified) { this.emailVerified = emailVerified; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public String getInstitution() { return institution; }
    public void setInstitution(String institution) { this.institution = institution; }
    public String getTargetExam() { return targetExam; }
    public void setTargetExam(String targetExam) { this.targetExam = targetExam; }
    public LocalDateTime getExamDate() { return examDate; }
    public void setExamDate(LocalDateTime examDate) { this.examDate = examDate; }
    public Integer getStreakCount() { return streakCount; }
    public void setStreakCount(Integer streakCount) { this.streakCount = streakCount; }
    public Integer getXpPoints() { return xpPoints; }
    public void setXpPoints(Integer xpPoints) { this.xpPoints = xpPoints; }
    public Integer getLevel() { return level; }
    public void setLevel(Integer level) { this.level = level; }
    public Boolean getProfileCompleted() { return profileCompleted; }
    public void setProfileCompleted(Boolean profileCompleted) { this.profileCompleted = profileCompleted; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public LocalDateTime getLastLoginAt() { return lastLoginAt; }
    public void setLastLoginAt(LocalDateTime lastLoginAt) { this.lastLoginAt = lastLoginAt; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private UUID id;
        private String email;
        private String password;
        private String name;
        private String avatarUrl;
        private String role = "user";
        private String googleId;
        private String appleId;
        private boolean emailVerified = false;
        private String bio;
        private String institution;
        private String targetExam;
        private LocalDateTime examDate;
        private Integer streakCount = 0;
        private Integer xpPoints = 0;
        private Integer level = 1;
        private Boolean profileCompleted = true;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        private LocalDateTime lastLoginAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder email(String email) { this.email = email; return this; }
        public Builder password(String password) { this.password = password; return this; }
        public Builder name(String name) { this.name = name; return this; }
        public Builder avatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; return this; }
        public Builder role(String role) { this.role = role; return this; }
        public Builder googleId(String googleId) { this.googleId = googleId; return this; }
        public Builder appleId(String appleId) { this.appleId = appleId; return this; }
        public Builder emailVerified(boolean emailVerified) { this.emailVerified = emailVerified; return this; }
        public Builder bio(String bio) { this.bio = bio; return this; }
        public Builder institution(String institution) { this.institution = institution; return this; }
        public Builder targetExam(String targetExam) { this.targetExam = targetExam; return this; }
        public Builder examDate(LocalDateTime examDate) { this.examDate = examDate; return this; }
        public Builder streakCount(Integer streakCount) { this.streakCount = streakCount; return this; }
        public Builder xpPoints(Integer xpPoints) { this.xpPoints = xpPoints; return this; }
        public Builder level(Integer level) { this.level = level; return this; }
        public Builder profileCompleted(Boolean profileCompleted) { this.profileCompleted = profileCompleted; return this; }
        public Builder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }
        public Builder lastLoginAt(LocalDateTime lastLoginAt) { this.lastLoginAt = lastLoginAt; return this; }

        public User build() {
            return new User(id, email, password, name, avatarUrl, role, googleId, appleId, emailVerified, bio, institution, targetExam, examDate, streakCount, xpPoints, level, profileCompleted, createdAt, updatedAt, lastLoginAt);
        }
    }
}
