package com.studyield.backend.service;

import com.studyield.backend.dto.ResearchDtos.CreateResearchRequest;
import com.studyield.backend.entity.ResearchSession;
import com.studyield.backend.entity.User;
import com.studyield.backend.repository.ResearchSessionRepository;
import com.studyield.backend.repository.UserRepository;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@SuppressWarnings("null")
public class ResearchService {

    private final ResearchSessionRepository researchSessionRepository;
    private final UserRepository userRepository;

    public ResearchService(ResearchSessionRepository researchSessionRepository, UserRepository userRepository) {
        this.researchSessionRepository = researchSessionRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<ResearchSession> getUserSessions(@NonNull UUID userId) {
        return researchSessionRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public ResearchSession getSession(@NonNull UUID id) {
        return researchSessionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Research session not found with ID: " + id));
    }

    @Transactional
    public ResearchSession createSession(@NonNull UUID userId, @NonNull CreateResearchRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));

        String synthesis = "### Deep Research Report for: " + req.getQuery() + "\n\n" +
                "1. **Overview**: Modern full-stack architectures decouple frontend components from backend REST services.\n" +
                "2. **Key Insights**: Using Spring Boot with Hibernate provides robust data persistence, while React delivers fluid UI updates.\n" +
                "3. **Conclusion**: Implementation achieves high throughput, security via JWT, and modular scalability.";

        String sourcesJson = "[{\"title\": \"Spring Boot Docs\", \"url\": \"https://spring.io\"}, {\"title\": \"React Guide\", \"url\": \"https://react.dev\"}]";

        ResearchSession session = ResearchSession.builder()
                .user(user)
                .query(req.getQuery())
                .resultsJson(sourcesJson)
                .synthesizedReport(synthesis)
                .build();

        return Objects.requireNonNull(researchSessionRepository.save(session));
    }
}
