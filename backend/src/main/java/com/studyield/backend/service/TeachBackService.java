package com.studyield.backend.service;

import com.studyield.backend.security.ResourceAccess;

import com.fasterxml.jackson.databind.JsonNode;
import com.studyield.backend.dto.TeachBackDtos.CreateTeachBackRequest;
import com.studyield.backend.dto.TeachBackDtos.SubmitTeachBackRequest;
import com.studyield.backend.entity.TeachBackSession;
import com.studyield.backend.entity.User;
import com.studyield.backend.repository.TeachBackSessionRepository;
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
public class TeachBackService {

    private static final Logger log = LoggerFactory.getLogger(TeachBackService.class);

    private final TeachBackSessionRepository teachBackSessionRepository;
    private final UserRepository userRepository;
    private final OpenRouterAiService openRouterAiService;

    @org.springframework.beans.factory.annotation.Autowired private StudySetService studySets;

    public TeachBackService(TeachBackSessionRepository teachBackSessionRepository, UserRepository userRepository, OpenRouterAiService openRouterAiService) {
        this.teachBackSessionRepository = teachBackSessionRepository;
        this.userRepository = userRepository;
        this.openRouterAiService = openRouterAiService;
    }

    @Transactional(readOnly = true)
    public List<TeachBackSession> getUserSessions(@NonNull UUID userId) {
        return teachBackSessionRepository.findByUser_IdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public TeachBackSession getSession(@NonNull UUID id) {
        TeachBackSession resource = teachBackSessionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Teach-back session not found with ID: " + id));
        ResourceAccess.requireOwner(resource.getUser().getId());
        return resource;
    }

    @Transactional
    public void deleteSession(@NonNull UUID id) {
        getSession(id);
        if (!teachBackSessionRepository.existsById(id)) {
            throw new IllegalArgumentException("Teach-back session not found with ID: " + id);
        }
        teachBackSessionRepository.deleteById(id);
    }

    @Transactional
    public TeachBackSession createSession(@NonNull UUID userId, @NonNull CreateTeachBackRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));

        String topic = (req.getTopic() != null && !req.getTopic().isBlank()) ? req.getTopic().trim() : "General Topic";
        if (topic.length() > 200) {
            topic = topic.substring(0, 200);
        }
        String reference = req.getReferenceContent() != null ? req.getReferenceContent().trim() : null;
        if (reference != null && reference.length() > 12000) {
            reference = reference.substring(0, 12000);
        }

        if (req.getStudySetId()!=null) {
            var set = studySets.getStudySet(req.getStudySetId());
            if (reference == null || reference.isBlank()) {
                reference = OpenRouterAiService.truncate(set.getFlashcards().stream()
                        .map(card -> card.getFront()+" "+card.getBack()).collect(java.util.stream.Collectors.joining("\n")),12000);
            }
        }
        // Never pre-fill the explanation: the student writes it in step 1.
        TeachBackSession session = TeachBackSession.builder()
                .user(user)
                .topic(topic)
                .userExplanation(null)
                .referenceContent((reference == null || reference.isBlank()) ? null : reference)
                .status("pending")
                .build();
        if (req.getStudySetId()!=null) session.setStudySetId(req.getStudySetId().toString());

        return Objects.requireNonNull(teachBackSessionRepository.save(session));
    }

    @Transactional
    public TeachBackSession submitExplanation(@NonNull UUID id, @NonNull SubmitTeachBackRequest req) {
        TeachBackSession session = getSession(id);
        String explanation = req.getUserExplanation();
        if (explanation == null || explanation.isBlank()) {
            throw new IllegalArgumentException("Your explanation is empty. Write a few sentences before submitting.");
        }
        explanation = explanation.trim();
        if (explanation.length() < 20) {
            throw new IllegalArgumentException("Your explanation is too short. Aim for at least a few sentences.");
        }
        session.setUserExplanation(explanation.length() > 12000 ? explanation.substring(0, 12000) : explanation);
        session.setStatus("submitted");

        return Objects.requireNonNull(teachBackSessionRepository.save(session));
    }

    /**
     * Full evaluate flow used by POST /{id}/evaluate: scores the stored
     * explanation, marks the session evaluated, and awards XP by overall score.
     */
    @Transactional
    public TeachBackSession evaluate(@NonNull UUID id) {
        TeachBackSession session = getSession(id);
        String explanation = session.getUserExplanation();
        if (explanation == null || explanation.isBlank()) {
            throw new IllegalArgumentException("Submit your explanation before requesting an evaluation.");
        }
        session.setEvaluationJson(evaluateWithAi(session.getTopic(), session.getReferenceContent(), explanation));
        session.setStatus("evaluated");
        int overall = extractOverallScore(session.getEvaluationJson());
        session.setXpAwarded(overall >= 80 ? 100 : overall >= 60 ? 60 : 25);
        try {
            userRepository.findById(session.getUser().getId()).ifPresent(u -> {
                int xp = session.getXpAwarded() != null ? session.getXpAwarded() : 0;
                u.setXpPoints((u.getXpPoints() != null ? u.getXpPoints() : 0) + xp);
                userRepository.save(u);
            });
        } catch (Exception ex) {
            log.warn("Could not award XP for teach-back {}: {}", id, ex.toString());
        }
        return Objects.requireNonNull(teachBackSessionRepository.save(session));
    }

    private static int extractOverallScore(String evaluationJson) {
        if (evaluationJson == null || evaluationJson.isBlank()) {
            return 0;
        }
        try {
            com.fasterxml.jackson.databind.ObjectMapper m = new com.fasterxml.jackson.databind.ObjectMapper();
            return m.readTree(evaluationJson).path("overallScore").asInt(0);
        } catch (Exception ignored) {
            return 0;
        }
    }

    private String evaluateWithAi(String topic, String referenceContent, String userExplanation) {
        String safeExplanation = userExplanation != null ? userExplanation : "(no explanation provided)";
        String json = openRouterAiService.chatJson(
                "You are a strict but encouraging teacher scoring a student's explanation using the Feynman technique.",
                "Topic: " + topic
                        + "\nReference material:\n" + OpenRouterAiService.truncate(referenceContent != null ? referenceContent : topic, 3000)
                        + "\nStudent explanation:\n" + OpenRouterAiService.truncate(safeExplanation, 4000)
                        + "\nScore the explanation and respond as JSON with: \"overallScore\" (0-100), "
                        + "\"accuracy\": {\"score\": 0-100, \"feedback\": string}, "
                        + "\"clarity\": {\"score\": 0-100, \"feedback\": string}, "
                        + "\"completeness\": {\"score\": 0-100, \"feedback\": string}, "
                        + "\"understanding\": {\"score\": 0-100, \"feedback\": string}, "
                        + "\"misconceptions\": [strings], \"strengths\": [strings], "
                        + "\"suggestions\": [strings], \"followUpQuestions\": [strings].",
                0.4, 2500);
        JsonNode node = openRouterAiService.parseJson(json);
        if (node == null || !node.has("overallScore")) {
            if (openRouterAiService.isConfigured()) {
                log.warn("OpenRouter teach-back evaluation failed, using fallback score");
            }
            return "{\"overallScore\": 72, \"accuracy\": {\"score\": 75, \"feedback\": \"Covers the main idea; verify key details.\"}, "
                    + "\"clarity\": {\"score\": 70, \"feedback\": \"Mostly clear; define terms explicitly.\"}, "
                    + "\"completeness\": {\"score\": 68, \"feedback\": \"Add examples for full coverage.\"}, "
                    + "\"understanding\": {\"score\": 74, \"feedback\": \"Solid grasp of fundamentals.\"}, "
                    + "\"misconceptions\": [], \"strengths\": [\"Clear structure\"], "
                    + "\"suggestions\": [\"Add a concrete example\"], \"followUpQuestions\": [\"Can you explain it in one sentence?\"]}";
        }
        // Normalize: clamp scores to 0-100 and coerce arrays — the client trusts this shape.
        try {
            com.fasterxml.jackson.databind.ObjectMapper m = new com.fasterxml.jackson.databind.ObjectMapper();
            com.fasterxml.jackson.databind.node.ObjectNode out = m.createObjectNode();
            out.put("overallScore", clamp(node.path("overallScore").asInt(0)));
            for (String dim : new String[]{"accuracy", "clarity", "completeness", "understanding"}) {
                com.fasterxml.jackson.databind.node.ObjectNode d = m.createObjectNode();
                d.put("score", clamp(node.path(dim).path("score").asInt(0)));
                d.put("feedback", node.path(dim).path("feedback").asText(""));
                out.set(dim, d);
            }
            for (String list : new String[]{"misconceptions", "strengths", "suggestions", "followUpQuestions"}) {
                com.fasterxml.jackson.databind.node.ArrayNode arr = m.createArrayNode();
                com.fasterxml.jackson.databind.JsonNode src = node.path(list);
                if (src.isArray()) {
                    src.forEach(e -> { if (!e.asText("").isBlank()) arr.add(e.asText()); });
                }
                out.set(list, arr);
            }
            return m.writeValueAsString(out);
        } catch (Exception ex) {
            log.warn("Could not normalize teach-back evaluation: {}", ex.toString());
            return json;
        }
    }

    private static int clamp(int score) {
        return Math.min(100, Math.max(0, score));
    }

    /** Topic essentials card (GET /teach-back/{id}/essentials) — returned as a parsed object. */
    public java.util.Map<String, Object> essentialsFor(@NonNull UUID id) {
        TeachBackSession session = getSession(id);
        String json = openRouterAiService.chatJson(
                "You are a study coach that prepares quick topic briefings.",
                "Prepare a quick briefing for the topic: " + session.getTopic()
                        + ". Respond as JSON with: \"summary\" (2-3 sentences), "
                        + "\"keyTerms\" (array of 3-6 strings), \"commonPitfalls\" (array of 2-4 strings), "
                        + "\"examplePrompt\" (string, one practice prompt).",
                0.5, 1200);
        java.util.Map<String, Object> out = new java.util.LinkedHashMap<>();
        JsonNode node = openRouterAiService.parseJson(json);
        if (node != null && node.isObject()) {
            java.util.List<String> keyTerms = new java.util.ArrayList<>();
            java.util.List<String> pitfalls = new java.util.ArrayList<>();
            if (node.path("keyTerms").isArray()) {
                node.path("keyTerms").forEach(e -> { if (!e.asText("").isBlank()) keyTerms.add(e.asText()); });
            }
            if (node.path("commonPitfalls").isArray()) {
                node.path("commonPitfalls").forEach(e -> { if (!e.asText("").isBlank()) pitfalls.add(e.asText()); });
            }
            out.put("summary", node.path("summary").asText(""));
            out.put("keyTerms", keyTerms);
            out.put("commonPitfalls", pitfalls.isEmpty()
                    ? java.util.List.of("Memorizing without understanding")
                    : pitfalls);
            out.put("examplePrompt", node.path("examplePrompt").asText("Explain " + session.getTopic() + " to a 12-year-old."));
            if (!((String) out.get("summary")).isBlank()) {
                return out;
            }
        }
        out.put("summary", "Explain " + session.getTopic() + " in your own words, starting from first principles.");
        out.put("keyTerms", java.util.List.of());
        out.put("commonPitfalls", java.util.List.of("Memorizing without understanding"));
        out.put("examplePrompt", "Explain " + session.getTopic() + " to a 12-year-old.");
        return out;
    }

    /** Start a Socratic challenge (POST /teach-back/{id}/challenge/start). Persists chat history. */
    @Transactional
    public java.util.List<java.util.Map<String, Object>> startChallenge(@NonNull UUID id) {
        TeachBackSession session = getSession(id);
        String explanation = session.getUserExplanation() != null ? session.getUserExplanation() : "";
        StringBuilder ctx = new StringBuilder("The student is learning about: " + session.getTopic());
        if (session.getReferenceContent() != null && !session.getReferenceContent().isBlank()) {
            ctx.append("\nReference material:\n").append(OpenRouterAiService.truncate(session.getReferenceContent(), 2000));
        }
        String question = openRouterAiService.chat(
                "You are a Socratic tutor that challenges students with one probing question at a time.",
                ctx + "\nTheir explanation so far:\n" + OpenRouterAiService.truncate(explanation, 3000)
                        + "\nAsk exactly ONE probing question that tests the deepest part of their understanding. "
                        + "Respond with only the question, no preamble.",
                0.7, 400);
        if (question == null || question.isBlank()) {
            question = "What is the single most important idea behind " + session.getTopic() + ", and why does it matter?";
        }
        appendChallengeMessage(session, "ai", question.trim());
        teachBackSessionRepository.save(session);
        return session.getChallengeMessages();
    }

    /** Respond to a challenge message (POST /teach-back/{id}/challenge/respond). Persists chat history. */
    @Transactional
    public ChallengeResult respondToChallenge(@NonNull UUID id, String message) {
        TeachBackSession session = getSession(id);
        String clean = message != null ? message.trim() : "";
        if (clean.isEmpty()) {
            throw new IllegalArgumentException("Your reply is empty. Respond to the AI's question first.");
        }
        if (clean.length() > 4000) {
            clean = clean.substring(0, 4000);
        }
        appendChallengeMessage(session, "user", clean);
        StringBuilder ctx = new StringBuilder("Topic: " + session.getTopic());
        if (session.getReferenceContent() != null && !session.getReferenceContent().isBlank()) {
            ctx.append("\nReference material:\n").append(OpenRouterAiService.truncate(session.getReferenceContent(), 2000));
        }
        String reply = openRouterAiService.chat(
                "You are a Socratic tutor. Reply briefly, then ask one follow-up question.",
                ctx + "\nStudent says: " + clean
                        + "\nGive short feedback (1-2 sentences), then ask one follow-up question. "
                        + "End your response with either [CONVINCED] if the student shows mastery, or [CONTINUE] otherwise.",
                0.7, 600);
        if (reply == null || reply.isBlank()) {
            reply = "Interesting point. Can you go one level deeper on why that is true? [CONTINUE]";
        }
        boolean convinced = reply.contains("[CONVINCED]");
        reply = reply.replace("[CONVINCED]", "").replace("[CONTINUE]", "").trim();
        if (reply.isBlank()) {
            reply = "Good effort — tell me more about the key mechanism involved.";
        }
        appendChallengeMessage(session, "ai", reply);
        teachBackSessionRepository.save(session);
        return new ChallengeResult(reply, convinced, session.getChallengeMessages());
    }

    private void appendChallengeMessage(TeachBackSession session, String role, String content) {
        try {
            com.fasterxml.jackson.databind.ObjectMapper m = new com.fasterxml.jackson.databind.ObjectMapper();
            String raw = session.getChallengeMessagesJson() != null ? session.getChallengeMessagesJson() : "[]";
            com.fasterxml.jackson.databind.JsonNode n = m.readTree(raw);
            com.fasterxml.jackson.databind.node.ArrayNode arr = n != null && n.isArray()
                    ? (com.fasterxml.jackson.databind.node.ArrayNode) n
                    : m.createArrayNode();
            com.fasterxml.jackson.databind.node.ObjectNode msg = m.createObjectNode();
            msg.put("role", role);
            msg.put("content", content);
            msg.put("timestamp", java.time.Instant.now().toString());
            arr.add(msg);
            while (arr.size() > 30) {
                arr.remove(0);
            }
            session.setChallengeMessagesJson(m.writeValueAsString(arr));
        } catch (Exception ex) {
            log.warn("Could not append challenge message: {}", ex.toString());
        }
    }

    public static class ChallengeResult {
        private final String message;
        private final boolean convinced;
        private final java.util.List<java.util.Map<String, Object>> messages;

        public ChallengeResult(String message, boolean convinced) {
            this(message, convinced, java.util.List.of());
        }

        public ChallengeResult(String message, boolean convinced, java.util.List<java.util.Map<String, Object>> messages) {
            this.message = message;
            this.convinced = convinced;
            this.messages = messages != null ? messages : java.util.List.of();
        }

        public String getMessage() { return message; }
        public boolean isConvinced() { return convinced; }
        public java.util.List<java.util.Map<String, Object>> getMessages() { return messages; }
    }
}
