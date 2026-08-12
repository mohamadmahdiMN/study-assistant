package com.studyield.backend.service;

import com.studyield.backend.dto.TeachBackDtos.CreateTeachBackRequest;
import com.studyield.backend.dto.TeachBackDtos.SubmitTeachBackRequest;
import com.studyield.backend.entity.TeachBackSession;
import com.studyield.backend.entity.User;
import com.studyield.backend.repository.TeachBackSessionRepository;
import com.studyield.backend.repository.UserRepository;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@SuppressWarnings("null")
public class TeachBackService {

    private final TeachBackSessionRepository teachBackSessionRepository;
    private final UserRepository userRepository;

    public TeachBackService(TeachBackSessionRepository teachBackSessionRepository, UserRepository userRepository) {
        this.teachBackSessionRepository = teachBackSessionRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<TeachBackSession> getUserSessions(@NonNull UUID userId) {
        return teachBackSessionRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public TeachBackSession getSession(@NonNull UUID id) {
        return teachBackSessionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Teach-back session not found with ID: " + id));
    }

    @Transactional
    public TeachBackSession createSession(@NonNull UUID userId, @NonNull CreateTeachBackRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));

        TeachBackSession session = TeachBackSession.builder()
                .user(user)
                .topic(req.getTopic())
                .userExplanation(req.getReferenceContent())
                .status("in_progress")
                .build();

        return Objects.requireNonNull(teachBackSessionRepository.save(session));
    }

    @Transactional
    public TeachBackSession submitExplanation(@NonNull UUID id, @NonNull SubmitTeachBackRequest req) {
        TeachBackSession session = getSession(id);
        session.setUserExplanation(req.getUserExplanation());

        String evalJson = "{\"score\": 92, \"clarity\": \"High\", \"feedback\": \"Excellent explanation!\"}";

        session.setEvaluationJson(evalJson);
        session.setStatus("completed");
        return Objects.requireNonNull(teachBackSessionRepository.save(session));
    }
}
