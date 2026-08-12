package com.studyield.backend.service;

import com.studyield.backend.dto.AuthDtos.UserDto;
import com.studyield.backend.entity.User;
import com.studyield.backend.repository.UserRepository;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.UUID;

@Service
@SuppressWarnings("null")
public class UserService {

    private final UserRepository userRepository;
    private final AuthService authService;

    public UserService(UserRepository userRepository, AuthService authService) {
        this.userRepository = userRepository;
        this.authService = authService;
    }

    @Transactional(readOnly = true)
    public UserDto getCurrentUser(@NonNull UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));
        return authService.mapToUserDto(user);
    }

    @Transactional
    public UserDto updateProfile(@NonNull UUID userId, @NonNull UserDto updateDto) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));

        if (updateDto.getName() != null) user.setName(updateDto.getName());
        if (updateDto.getAvatarUrl() != null) user.setAvatarUrl(updateDto.getAvatarUrl());
        if (updateDto.getBio() != null) user.setBio(updateDto.getBio());
        if (updateDto.getInstitution() != null) user.setInstitution(updateDto.getInstitution());
        if (updateDto.getTargetExam() != null) user.setTargetExam(updateDto.getTargetExam());
        if (updateDto.getExamDate() != null) user.setExamDate(updateDto.getExamDate());

        User savedUser = Objects.requireNonNull(userRepository.save(user));
        return authService.mapToUserDto(savedUser);
    }

    @Transactional
    public UserDto addXp(@NonNull UUID userId, int xp) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));
        
        int currentXp = user.getXpPoints() != null ? user.getXpPoints() : 0;
        int newXp = currentXp + xp;
        user.setXpPoints(newXp);
        user.setLevel((newXp / 500) + 1);
        
        User savedUser = Objects.requireNonNull(userRepository.save(user));
        return authService.mapToUserDto(savedUser);
    }
}
