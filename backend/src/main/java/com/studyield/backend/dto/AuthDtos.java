package com.studyield.backend.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public class AuthDtos {

    public static class LoginRequest {
        private String email;
        private String password;

        public LoginRequest() {}
        public LoginRequest(String email, String password) {
            this.email = email;
            this.password = password;
        }

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }

    public static class RegisterRequest {
        @jakarta.validation.constraints.NotBlank
        private String name;
        @jakarta.validation.constraints.NotBlank
        @jakarta.validation.constraints.Email
        private String email;
        @jakarta.validation.constraints.NotBlank
        @jakarta.validation.constraints.Size(min = 8, max = 128)
        private String password;

        public RegisterRequest() {}
        public RegisterRequest(String name, String email, String password) {
            this.name = name;
            this.email = email;
            this.password = password;
        }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }

    public static class TokenDto {
        private String accessToken;
        private String refreshToken;
        private long expiresIn;

        public TokenDto() {}
        public TokenDto(String accessToken, String refreshToken, long expiresIn) {
            this.accessToken = accessToken;
            this.refreshToken = refreshToken;
            this.expiresIn = expiresIn;
        }

        public String getAccessToken() { return accessToken; }
        public void setAccessToken(String accessToken) { this.accessToken = accessToken; }
        public String getRefreshToken() { return refreshToken; }
        public void setRefreshToken(String refreshToken) { this.refreshToken = refreshToken; }
        public long getExpiresIn() { return expiresIn; }
        public void setExpiresIn(long expiresIn) { this.expiresIn = expiresIn; }
    }

    public static class AuthResponse {
        private String token;
        private TokenDto tokens;
        private UserDto user;

        public AuthResponse() {}
        public AuthResponse(String token, TokenDto tokens, UserDto user) {
            this.token = token;
            this.tokens = tokens;
            this.user = user;
        }

        public String getToken() { return token; }
        public void setToken(String token) { this.token = token; }
        public TokenDto getTokens() { return tokens; }
        public void setTokens(TokenDto tokens) { this.tokens = tokens; }
        public UserDto getUser() { return user; }
        public void setUser(UserDto user) { this.user = user; }

        public static AuthResponseBuilder builder() { return new AuthResponseBuilder(); }
        public static class AuthResponseBuilder {
            private String token;
            private TokenDto tokens;
            private UserDto user;

            public AuthResponseBuilder token(String token) {
                this.token = token;
                this.tokens = new TokenDto(token, token, 86400000L);
                return this;
            }
            public AuthResponseBuilder tokens(TokenDto tokens) { this.tokens = tokens; return this; }
            public AuthResponseBuilder user(UserDto user) { this.user = user; return this; }
            public AuthResponse build() { return new AuthResponse(token, tokens, user); }
        }
    }

    public static class UserDto {
        public boolean emailVerified;
        private UUID id;
        private String email;
        private String name;
        private String avatarUrl;
        private String role;
        private String bio;
        private String institution;
        private String targetExam;
        private LocalDateTime examDate;
        private Integer streakCount;
        private Integer xpPoints;
        private Integer level;
        private Boolean profileCompleted;

        public UserDto() {}
        public UserDto(UUID id, String email, String name, String avatarUrl, String role, String bio, String institution, String targetExam, LocalDateTime examDate, Integer streakCount, Integer xpPoints, Integer level, Boolean profileCompleted) {
            this.id = id;
            this.email = email;
            this.name = name;
            this.avatarUrl = avatarUrl;
            this.role = role;
            this.bio = bio;
            this.institution = institution;
            this.targetExam = targetExam;
            this.examDate = examDate;
            this.streakCount = streakCount;
            this.xpPoints = xpPoints;
            this.level = level;
            this.profileCompleted = profileCompleted;
        }

        public UUID getId() { return id; }
        public void setId(UUID id) { this.id = id; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getAvatarUrl() { return avatarUrl; }
        public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }
        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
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

        public static UserDtoBuilder builder() { return new UserDtoBuilder(); }
        public static class UserDtoBuilder {
            private UUID id; private String email; private String name; private String avatarUrl; private String role;
            private String bio; private String institution; private String targetExam; private LocalDateTime examDate;
            private Integer streakCount; private Integer xpPoints; private Integer level; private Boolean profileCompleted;

            public UserDtoBuilder id(UUID id) { this.id = id; return this; }
            public UserDtoBuilder email(String email) { this.email = email; return this; }
            public UserDtoBuilder name(String name) { this.name = name; return this; }
            public UserDtoBuilder avatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; return this; }
            public UserDtoBuilder role(String role) { this.role = role; return this; }
            public UserDtoBuilder bio(String bio) { this.bio = bio; return this; }
            public UserDtoBuilder institution(String institution) { this.institution = institution; return this; }
            public UserDtoBuilder targetExam(String targetExam) { this.targetExam = targetExam; return this; }
            public UserDtoBuilder examDate(LocalDateTime examDate) { this.examDate = examDate; return this; }
            public UserDtoBuilder streakCount(Integer streakCount) { this.streakCount = streakCount; return this; }
            public UserDtoBuilder xpPoints(Integer xpPoints) { this.xpPoints = xpPoints; return this; }
            public UserDtoBuilder level(Integer level) { this.level = level; return this; }
            public UserDtoBuilder profileCompleted(Boolean profileCompleted) { this.profileCompleted = profileCompleted; return this; }

            public UserDto build() {
                return new UserDto(id, email, name, avatarUrl, role, bio, institution, targetExam, examDate, streakCount, xpPoints, level, profileCompleted);
            }
        }
    }

    public static class ChangePasswordRequest {
        private String oldPassword;
        private String newPassword;
        public ChangePasswordRequest() {}
        public ChangePasswordRequest(String oldPassword, String newPassword) {
            this.oldPassword = oldPassword;
            this.newPassword = newPassword;
        }
        public String getOldPassword() { return oldPassword; }
        public void setOldPassword(String oldPassword) { this.oldPassword = oldPassword; }
        public String getNewPassword() { return newPassword; }
        public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
    }

    public static class ResetPasswordRequest {
        private String token;
        private String newPassword;
        public ResetPasswordRequest() {}
        public ResetPasswordRequest(String token, String newPassword) {
            this.token = token;
            this.newPassword = newPassword;
        }
        public String getToken() { return token; }
        public void setToken(String token) { this.token = token; }
        public String getNewPassword() { return newPassword; }
        public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
    }

    public static class ForgotPasswordRequest {
        private String email;
        public ForgotPasswordRequest() {}
        public ForgotPasswordRequest(String email) { this.email = email; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
    }
}
