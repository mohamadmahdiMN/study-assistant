package com.studyield.backend.service;

import com.studyield.backend.dto.AuthDtos.UserDto;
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
class UserServiceTest {

    private UserRepository userRepository;
    private AuthService authService;
    private UserService userService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        JwtTokenProvider tokenProvider = new JwtTokenProvider();
        AuthenticationManager authenticationManager = mock(AuthenticationManager.class);

        authService = new AuthService(userRepository, passwordEncoder, tokenProvider, authenticationManager);
        userService = new UserService(userRepository, authService);
    }

    @Test
    void testGetCurrentUserSuccess() {
        UUID userId = UUID.randomUUID();
        User user = User.builder()
                .id(userId)
                .name("John Doe")
                .email("john@example.com")
                .role("user")
                .xpPoints(100)
                .level(1)
                .build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        UserDto dto = userService.getCurrentUser(userId);

        assertThat(dto).isNotNull();
        assertThat(dto.getId()).isEqualTo(userId);
        assertThat(dto.getName()).isEqualTo("John Doe");
        assertThat(dto.getEmail()).isEqualTo("john@example.com");
    }

    @Test
    void testGetCurrentUserNotFound() {
        UUID userId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getCurrentUser(userId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("User not found");
    }

    @Test
    void testAddXp() {
        UUID userId = UUID.randomUUID();
        User user = User.builder()
                .id(userId)
                .name("John Doe")
                .email("john@example.com")
                .xpPoints(100)
                .level(1)
                .build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        UserDto updatedDto = userService.addXp(userId, 500);

        assertThat(updatedDto.getXpPoints()).isEqualTo(600);
        assertThat(updatedDto.getLevel()).isEqualTo(2);
    }
}
