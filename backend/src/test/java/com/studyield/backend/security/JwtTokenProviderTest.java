package com.studyield.backend.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class JwtTokenProviderTest {

    private JwtTokenProvider tokenProvider;

    @BeforeEach
    void setUp() {
        tokenProvider = new JwtTokenProvider();
    }

    @Test
    void testGenerateAndValidateToken() {
        UUID userId = UUID.randomUUID();
        String email = "testuser@example.com";

        String token = tokenProvider.generateToken(userId, email);
        assertThat(token).isNotNull().isNotEmpty();

        boolean isValid = tokenProvider.validateToken(token);
        assertThat(isValid).isTrue();

        UUID extractedUserId = tokenProvider.getUserIdFromJWT(token);
        assertThat(extractedUserId).isEqualTo(userId);

        String extractedEmail = tokenProvider.getEmailFromJWT(token);
        assertThat(extractedEmail).isEqualTo(email);
    }

    @Test
    void testInvalidTokenValidation() {
        boolean isValid = tokenProvider.validateToken("invalid.jwt.token");
        assertThat(isValid).isFalse();
    }
}
