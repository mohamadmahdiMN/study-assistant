package com.studyield.backend.service;

import com.studyield.backend.security.ResourceAccess;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.studyield.backend.dto.LearningPathDtos.CreateLearningPathRequest;
import com.studyield.backend.entity.LearningPath;
import com.studyield.backend.entity.User;
import com.studyield.backend.repository.LearningPathRepository;
import com.studyield.backend.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@SuppressWarnings("null")
public class LearningPathService {

    private static final Logger log = LoggerFactory.getLogger(LearningPathService.class);

    private final LearningPathRepository learningPathRepository;
    private final UserRepository userRepository;
    private final OpenRouterAiService openRouterAiService;
    private final ObjectMapper objectMapper;

    public LearningPathService(LearningPathRepository learningPathRepository, UserRepository userRepository, OpenRouterAiService openRouterAiService, ObjectMapper objectMapper) {
        this.learningPathRepository = learningPathRepository;
        this.userRepository = userRepository;
        this.openRouterAiService = openRouterAiService;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<LearningPath> getUserPaths(@NonNull UUID userId) {
        return learningPathRepository.findByUser_IdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public LearningPath getPath(@NonNull UUID id) {
        LearningPath resource = learningPathRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Learning path not found with ID: " + id));
        ResourceAccess.requireOwner(resource.getUser().getId());
        return resource;
    }

    @Transactional
    public void deletePath(@NonNull UUID id) {
        getPath(id);
        if (!learningPathRepository.existsById(id)) {
            throw new IllegalArgumentException("Learning path not found with ID: " + id);
        }
        learningPathRepository.deleteById(id);
    }

    @Transactional
    public LearningPath createPath(@NonNull UUID userId, @NonNull CreateLearningPathRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));

        String subject = req.effectiveSubject();
        String difficulty = req.effectiveDifficulty();
        String modulesJson = buildModulesJson(req.effectiveTitle(), subject, difficulty, req.getTargetLevel(), req.getAvailableHoursPerWeek());

        LearningPath path = LearningPath.builder()
                .user(user)
                .title(req.effectiveTitle())
                .description(req.getDescription())
                .subject(subject)
                .modulesJson(modulesJson)
                .progressPercentage(0)
                .build();

        return Objects.requireNonNull(learningPathRepository.save(path));
    }

    /** POST /learning-paths/generate — same as create, driven by topic/levels. */
    @Transactional
    public LearningPath generatePath(@NonNull UUID userId, @NonNull CreateLearningPathRequest req) {
        return createPath(userId, req);
    }

    /** POST /learning-paths/{id}/steps/{stepId}/complete */
    @Transactional
    public LearningPath completeStep(@NonNull UUID id, @NonNull String stepId) {
        LearningPath path = getPath(id);
        try {
            JsonNode modules = objectMapper.readTree(path.getModulesJson() != null ? path.getModulesJson() : "[]");
            if (modules.isArray()) {
                int total = 0;
                int done = 0;
                for (JsonNode m : modules) {
                    total++;
                    if (m.isObject()) {
                        ObjectNode obj = (ObjectNode) m;
                        String mid = obj.path("id").asText("");
                        if (mid.equals(stepId)) {
                            obj.put("completed", true);
                            obj.put("isCompleted", true);
                        }
                        if (obj.path("completed").asBoolean(false) || obj.path("isCompleted").asBoolean(false)) {
                            done++;
                        }
                    }
                }
                path.setModulesJson(objectMapper.writeValueAsString(modules));
                path.setProgressPercentage(total == 0 ? 0 : (int) Math.round(done * 100.0 / total));
            }
        } catch (Exception ex) {
            log.warn("Could not update learning path step: {}", ex.toString());
        }
        return Objects.requireNonNull(learningPathRepository.save(path));
    }

    private String buildModulesJson(String title, String subject, String difficulty, String targetLevel, Integer hoursPerWeek) {
        String json = openRouterAiService.chatJson(
                "You are a curriculum designer that builds structured learning paths.",
                "Design a learning path titled \"" + title + "\" for subject: " + subject
                        + " (learner level: " + difficulty
                        + (targetLevel != null && !targetLevel.isBlank() ? ", target level: " + targetLevel : "")
                        + (hoursPerWeek != null ? ", " + hoursPerWeek + " hours per week" : "")
                        + "). Respond as a JSON array of 4-7 milestone objects, each with: "
                        + "\"id\" (string like \"step-1\"), \"title\" (string), \"description\" (1 sentence), "
                        + "\"estimatedMinutes\" (number), \"completed\" (false).",
                0.5, 2500);
        JsonNode node = openRouterAiService.asArray(openRouterAiService.parseJson(json));
        if (node != null && node.isArray() && !node.isEmpty()) {
            try {
                ArrayNode normalized = objectMapper.createArrayNode();
                int order = 1;
                for (JsonNode m : node) {
                    if (!m.isObject()) {
                        continue;
                    }
                    ObjectNode obj = objectMapper.createObjectNode();
                    obj.put("id", m.path("id").asText("step-" + order));
                    obj.put("order", order);
                    obj.put("title", m.path("title").asText("Module " + order));
                    obj.put("description", m.path("description").asText(""));
                    obj.put("type", "study");
                    obj.put("estimatedMinutes", m.path("estimatedMinutes").asInt(60));
                    obj.put("isCompleted", false);
                    obj.put("completed", false);
                    normalized.add(obj);
                    order++;
                }
                if (!normalized.isEmpty()) {
                    return objectMapper.writeValueAsString(normalized);
                }
            } catch (Exception ex) {
                log.warn("Could not normalize AI learning path: {}", ex.toString());
            }
        } else if (openRouterAiService.isConfigured()) {
            log.warn("OpenRouter learning path generation failed, using fallback modules");
        }
        return "[{\"id\": \"step-1\", \"order\": 1, \"title\": \"Module 1: Foundations\", \"description\": \"Core concepts of " + subject + "\", \"type\": \"study\", \"estimatedMinutes\": 60, \"isCompleted\": false, \"completed\": false}, "
                + "{\"id\": \"step-2\", \"order\": 2, \"title\": \"Module 2: Advanced Topics\", \"description\": \"Deeper dive with practice\", \"type\": \"practice\", \"estimatedMinutes\": 90, \"isCompleted\": false, \"completed\": false}]";
    }
}
