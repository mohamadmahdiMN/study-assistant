package com.studyield.backend.service;

import com.studyield.backend.dto.LearningPathDtos.CreateLearningPathRequest;
import com.studyield.backend.entity.LearningPath;
import com.studyield.backend.entity.User;
import com.studyield.backend.repository.LearningPathRepository;
import com.studyield.backend.repository.UserRepository;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@SuppressWarnings("null")
public class LearningPathService {

    private final LearningPathRepository learningPathRepository;
    private final UserRepository userRepository;

    public LearningPathService(LearningPathRepository learningPathRepository, UserRepository userRepository) {
        this.learningPathRepository = learningPathRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<LearningPath> getUserPaths(@NonNull UUID userId) {
        return learningPathRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public LearningPath getPath(@NonNull UUID id) {
        return learningPathRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Learning path not found with ID: " + id));
    }

    @Transactional
    public LearningPath createPath(@NonNull UUID userId, @NonNull CreateLearningPathRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));

        String modulesJson = "[{\"id\": \"step-1\", \"title\": \"Module 1: Foundations\", \"completed\": false}, {\"id\": \"step-2\", \"title\": \"Module 2: Advanced Topics\", \"completed\": false}]";

        LearningPath path = LearningPath.builder()
                .user(user)
                .title(req.getTitle())
                .description(req.getDescription())
                .subject(req.getSubject() != null ? req.getSubject() : "Computer Science")
                .modulesJson(modulesJson)
                .progressPercentage(0)
                .build();

        return Objects.requireNonNull(learningPathRepository.save(path));
    }
}
