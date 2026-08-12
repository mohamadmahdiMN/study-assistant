package com.studyield.backend.service;

import com.studyield.backend.dto.AuthDtos.AuthResponse;
import com.studyield.backend.dto.AuthDtos.LoginRequest;
import com.studyield.backend.dto.AuthDtos.RegisterRequest;
import com.studyield.backend.entity.User;
import com.studyield.backend.repository.UserRepository;
import com.studyield.backend.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SuppressWarnings("null")
class AuthServiceTest {

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private JwtTokenProvider tokenProvider;
    private AuthenticationManager authenticationManager;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        tokenProvider = new JwtTokenProvider();
        authenticationManager = mock(AuthenticationManager.class);
        authService = new AuthService(userRepository, passwordEncoder, tokenProvider, authenticationManager);
    }

    @Test
    void testRegisterNewUserSuccess() {
        RegisterRequest request = new RegisterRequest("Test User", "newuser@example.com", "Password123!");

        when(userRepository.existsByEmail(request.getEmail())).thenReturn(false);
        when(passwordEncoder.encode(request.getPassword())).thenReturn("encodedPassword");

        User savedUser = User.builder()
                .id(UUID.randomUUID())
                .name(request.getName())
                .email(request.getEmail())
                .role("user")
                .build();

        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        AuthResponse response = authService.register(request);

        assertThat(response).isNotNull();
        assertThat(response.getToken()).isNotNull().isNotEmpty();
        assertThat(response.getTokens().getAccessToken()).isEqualTo(response.getToken());
        assertThat(response.getUser().getEmail()).isEqualTo("newuser@example.com");

        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    void testRegisterDuplicateEmailThrowsException() {
        RegisterRequest request = new RegisterRequest("Test User", "existing@example.com", "Password123!");
        when(userRepository.existsByEmail(request.getEmail())).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Email address already in use!");
    }

    @Test
    void testLoginSuccess() {
        LoginRequest request = new LoginRequest("user@example.com", "Password123!");
        UUID userId = UUID.randomUUID();

        User user = User.builder()
                .id(userId)
                .name("User")
                .email(request.getEmail())
                .role("user")
                .build();

        when(userRepository.findByEmail(request.getEmail())).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenReturn(user);

        AuthResponse response = authService.login(request);

        assertThat(response).isNotNull();
        assertThat(response.getToken()).isNotNull().isNotEmpty();
        assertThat(response.getUser().getEmail()).isEqualTo("user@example.com");
    }
}
