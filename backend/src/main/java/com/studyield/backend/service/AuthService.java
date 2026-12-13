package com.studyield.backend.service;

import com.studyield.backend.dto.AuthDtos.AuthResponse;
import com.studyield.backend.dto.AuthDtos.LoginRequest;
import com.studyield.backend.dto.AuthDtos.RegisterRequest;
import com.studyield.backend.dto.AuthDtos.UserDto;
import com.studyield.backend.entity.User;
import com.studyield.backend.repository.UserRepository;
import com.studyield.backend.security.JwtTokenProvider;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Objects;

@Service
@SuppressWarnings("null")
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final AuthenticationManager authenticationManager;

    public String email(java.util.UUID id) { return userRepository.findById(id).orElseThrow().getEmail(); }

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtTokenProvider tokenProvider, AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
        this.authenticationManager = authenticationManager;
    }

    @Transactional
    public AuthResponse register(@NonNull RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email address already in use!");
        }

        User user = User.builder()
                .name(request.getName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role("user")
                .emailVerified(false)
                .profileCompleted(true)
                .streakCount(0)
                .xpPoints(100)
                .level(1)
                .build();

        User savedUser = Objects.requireNonNull(userRepository.save(user));
        String token = tokenProvider.generateToken(savedUser.getId(), savedUser.getEmail());

        return AuthResponse.builder()
                .token(token)
                .user(mapToUserDto(savedUser))
                .build();
    }

    @Transactional
    public AuthResponse login(@NonNull LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        user.setLastLoginAt(LocalDateTime.now());
        User savedUser = Objects.requireNonNull(userRepository.save(user));

        String token = tokenProvider.generateToken(savedUser.getId(), savedUser.getEmail());

        return AuthResponse.builder()
                .token(token)
                .user(mapToUserDto(savedUser))
                .build();
    }

    @Transactional
    public void changePassword(java.util.UUID userId, String oldPassword, String newPassword) {
        User user = userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("User not found"));
        if (oldPassword == null || !passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new org.springframework.security.authentication.BadCredentialsException("Current password is incorrect");
        }
        if (newPassword == null || newPassword.length() < 8) throw new IllegalArgumentException("New password must have at least 8 characters");
        user.resetHash = null;
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public UserDto mapToUserDto(@NonNull User user) {
        UserDto dto = UserDto.builder()
                .id(user.getId())
                .email(user.getEmail())
                .name(user.getName())
                .avatarUrl(user.getAvatarUrl())
                .role(user.getRole())
                .bio(user.getBio())
                .institution(user.getInstitution())
                .targetExam(user.getTargetExam())
                .examDate(user.getExamDate())
                .streakCount(user.lastStudied != null && user.lastStudied.isBefore(java.time.LocalDate.now().minusDays(1)) ? 0 : user.getStreakCount())
                .xpPoints(user.getXpPoints())
                .level(user.getLevel())
                .profileCompleted(user.getProfileCompleted())
                .build();
        dto.emailVerified = user.isEmailVerified();
        return dto;
    }
}
