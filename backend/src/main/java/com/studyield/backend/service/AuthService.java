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
                .emailVerified(true)
                .profileCompleted(true)
                .streakCount(1)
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

    @Transactional(readOnly = true)
    public UserDto mapToUserDto(@NonNull User user) {
        return UserDto.builder()
                .id(user.getId())
                .email(user.getEmail())
                .name(user.getName())
                .avatarUrl(user.getAvatarUrl())
                .role(user.getRole())
                .bio(user.getBio())
                .institution(user.getInstitution())
                .targetExam(user.getTargetExam())
                .examDate(user.getExamDate())
                .streakCount(user.getStreakCount())
                .xpPoints(user.getXpPoints())
                .level(user.getLevel())
                .profileCompleted(user.getProfileCompleted())
                .build();
    }
}
