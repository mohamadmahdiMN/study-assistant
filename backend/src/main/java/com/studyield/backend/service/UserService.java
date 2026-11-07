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

    @Transactional(readOnly = true)
    public java.util.Map<String, Object> getPreferences(UUID userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("User not found"));
        var preferences = new java.util.LinkedHashMap<String, Object>();
        preferences.put("theme", "system");
        preferences.put("language", "en");
        if (user.getPreferencesJson() != null) {
            try {
                preferences.putAll(new com.fasterxml.jackson.databind.ObjectMapper().readValue(user.getPreferencesJson(), new com.fasterxml.jackson.core.type.TypeReference<java.util.Map<String, Object>>() {}));
            } catch (com.fasterxml.jackson.core.JsonProcessingException error) {
                throw new IllegalStateException("Stored preferences could not be read", error);
            }
        }
        return preferences;
    }

    @Transactional
    public java.util.Map<String, Object> updatePreferences(UUID userId, java.util.Map<String, Object> patch) {
        User user = userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("User not found"));
        var preferences = getPreferences(userId);
        preferences.putAll(patch);
        user.setPreferencesJson(new com.fasterxml.jackson.databind.ObjectMapper().valueToTree(preferences).toString());
        userRepository.save(user);
        return preferences;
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
