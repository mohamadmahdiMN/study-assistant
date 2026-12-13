package com.studyield.backend.service;

import com.studyield.backend.security.ResourceAccess;

import com.studyield.backend.dto.ContentDtos.CreateStudySetRequest;
import com.studyield.backend.entity.StudySet;
import com.studyield.backend.entity.User;
import com.studyield.backend.repository.StudySetRepository;
import com.studyield.backend.repository.UserRepository;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@SuppressWarnings("null")
public class StudySetService {

    private final StudySetRepository studySetRepository;
    private final UserRepository userRepository;

    public StudySetService(StudySetRepository studySetRepository, UserRepository userRepository) {
        this.studySetRepository = studySetRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<StudySet> getUserStudySets(@NonNull UUID userId) {
        return studySetRepository.findByUser_IdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public StudySet getStudySet(@NonNull UUID id) {
        StudySet resource = studySetRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Study set not found with ID: " + id));
        ResourceAccess.requireOwner(resource.getUser().getId());
        return resource;
    }

    @Transactional
    public StudySet createStudySet(@NonNull UUID userId, @NonNull CreateStudySetRequest req) {
        if (req.getTitle() == null || req.getTitle().isBlank()) throw new IllegalArgumentException("Study set title is required");
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));

        StudySet set = StudySet.builder()
                .user(user)
                .title(req.getTitle())
                .description(req.getDescription())
                .isPublic(req.getIsPublic() != null ? req.getIsPublic() : false)
                .tagsJson(req.getTagsJson())
                .coverImageUrl(req.getCoverImageUrl())
                .build();

        applyExam(set,req);
        return Objects.requireNonNull(studySetRepository.save(set));
    }

    @Transactional
    public StudySet updateStudySet(@NonNull UUID id, @NonNull CreateStudySetRequest req) {
        StudySet set = getStudySet(id);
        if (req.getTitle() != null) set.setTitle(req.getTitle());
        if (req.getDescription() != null) set.setDescription(req.getDescription());
        if (req.getIsPublic() != null) set.setIsPublic(req.getIsPublic());
        if (req.getTagsJson() != null) set.setTagsJson(req.getTagsJson());
        if (req.getCoverImageUrl() != null) set.setCoverImageUrl(req.getCoverImageUrl());

        applyExam(set,req);
        return Objects.requireNonNull(studySetRepository.save(set));
    }

    private void applyExam(StudySet set, CreateStudySetRequest req) {
        if (req.getExamSubject() != null) set.examSubject = req.getExamSubject();
        if (req.getExamDate() != null) {
            try {
                set.examDate = req.getExamDate().isBlank() ? null : java.time.LocalDate.parse(req.getExamDate());
            } catch (java.time.format.DateTimeParseException invalid) {
                throw new IllegalArgumentException("Invalid exam date");
            }
        }
    }

    @Transactional
    public void deleteStudySet(@NonNull UUID id) {
        getStudySet(id);
        studySetRepository.deleteById(id);
    }
}
