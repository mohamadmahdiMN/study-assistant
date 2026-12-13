package com.studyield.backend.service;

import com.studyield.backend.security.ResourceAccess;

import com.fasterxml.jackson.databind.JsonNode;
import com.studyield.backend.dto.ProblemSolverDtos.SolveProblemRequest;
import com.studyield.backend.entity.ProblemBookmark;
import com.studyield.backend.entity.ProblemSolvingSession;
import com.studyield.backend.entity.User;
import com.studyield.backend.repository.ProblemBookmarkRepository;
import com.studyield.backend.repository.ProblemSolvingSessionRepository;
import com.studyield.backend.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
@SuppressWarnings("null")
public class ProblemSolverService {

    private static final Logger log = LoggerFactory.getLogger(ProblemSolverService.class);

    private final ProblemSolvingSessionRepository sessionRepository;
    private final UserRepository userRepository;
    private final ProblemBookmarkRepository bookmarkRepository;
    private final OpenRouterAiService openRouterAiService;

    public ProblemSolverService(ProblemSolvingSessionRepository sessionRepository, UserRepository userRepository, ProblemBookmarkRepository bookmarkRepository, OpenRouterAiService openRouterAiService) {
        this.sessionRepository = sessionRepository;
        this.userRepository = userRepository;
        this.bookmarkRepository = bookmarkRepository;
        this.openRouterAiService = openRouterAiService;
    }

    @Transactional(readOnly = true)
    public List<ProblemSolvingSession> getUserSessions(@NonNull UUID userId) {
        return sessionRepository.findByUser_IdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public ProblemSolvingSession getSession(@NonNull UUID id) {
        ProblemSolvingSession resource = sessionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Problem solving session not found with ID: " + id));
        ResourceAccess.requireOwner(resource.getUser().getId());
        return resource;
    }

    @Transactional
    public void deleteSession(@NonNull UUID id) {
        getSession(id);
        if (!sessionRepository.existsById(id)) {
            throw new IllegalArgumentException("Problem solving session not found with ID: " + id);
        }
        sessionRepository.deleteById(id);
    }

    @Transactional
    public ProblemSolvingSession solveProblem(@NonNull UUID userId, @NonNull SolveProblemRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));

        String subject = req.getSubject() != null && !req.getSubject().isBlank() ? req.getSubject() : "Mathematics";
        String solutionJson = solveWithAi(req.getProblem(), subject);
        if (solutionJson == null) {
            solutionJson = "{\"steps\": [{\"title\": \"Identify given parameters\", \"explanation\": \"Examine problem statement.\"}, {\"title\": \"Apply core principle\", \"explanation\": \"Formulate mathematical transformation.\"}, {\"title\": \"Compute result\", \"explanation\": \"Final output computed.\"}], \"finalAnswer\": \"See steps above.\"}";
        }

        ProblemSolvingSession session = ProblemSolvingSession.builder()
                .user(user)
                .problemInput(req.getProblem())
                .subject(subject)
                .solutionOutputJson(solutionJson)
                .mode("single")
                .build();

        return Objects.requireNonNull(sessionRepository.save(session));
    }

    private static final String STYLE_RULES =
            "STYLE RULES (always):\n"
            + "- Reply in the SAME language as the student's message/problem.\n"
            + "- Be concise and friendly. Short sentences. No filler like 'Certainly!'.\n"
            + "- Use short paragraphs and bullet lists. NEVER use Markdown tables.\n"
            + "- Use at most one short heading. No titles like 'Detailed Explanation'.\n"
            + "- Code examples: one fenced block with the language tag.\n";

    private String solveWithAi(String problem, String subject) {
        String json = openRouterAiService.chatJson(
                "You are a patient expert tutor that solves problems step by step. " + STYLE_RULES,
                "Solve this " + subject + " problem step by step:\n" + OpenRouterAiService.truncate(problem, 4000)
                        + "\nRespond as JSON with: \"steps\" (array of objects like {\"title\":\"Step title\",\"explanation\":\"Step details\"}, 3-6 steps), "
                        + "\"finalAnswer\" (string with the final result).");
        JsonNode node = openRouterAiService.parseJson(json);
        if (node == null || !node.has("steps")) {
            if (openRouterAiService.isConfigured()) {
                log.warn("OpenRouter problem solving failed, using fallback steps");
            }
            return null;
        }
        return json;
    }

    /** Follow-up hint for an existing session. */
    public String hintForSession(@NonNull UUID id) {
        ProblemSolvingSession session = getSession(id);
        String hint = openRouterAiService.chat(
                "You are a patient tutor. Give only a small hint, never the full solution.",
                "Give hint " + session.hintCount + " of 3 (1 concept, 2 setup, 3 next calculation) for this " + session.getSubject() + " problem:\n"
                        + OpenRouterAiService.truncate(session.getProblemInput(), 2000)
                        + "\nSolution so far:\n" + OpenRouterAiService.truncate(session.getSolutionOutputJson(), 2000));
        return hint != null ? hint : "Break the problem into smaller parts and solve each part one at a time.";
    }

    /** Follow-up chat reply for an existing session. */
    public String chatReply(@NonNull UUID id, String message) {
        ProblemSolvingSession session = getSession(id);
        String reply = openRouterAiService.chat(
                "You are a helpful tutor answering a follow-up question about a solved problem. " + STYLE_RULES,
                "Original problem (" + session.getSubject() + "):\n" + OpenRouterAiService.truncate(session.getProblemInput(), 2000)
                        + "\nSolution:\n" + OpenRouterAiService.truncate(session.getSolutionOutputJson(), 3000)
                        + "\nPrevious messages: " + OpenRouterAiService.truncate(Objects.toString(session.messagesJson,""), 2000)
                        + "\nStudent question: " + message);
        return reply != null ? reply : "Great question! Review each solution step above and let me know which part is unclear.";
    }

    // ─── Bookmarks ──────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listBookmarks(@NonNull UUID userId) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (ProblemBookmark b : bookmarkRepository.findByUser_IdOrderByCreatedAtDesc(userId)) {
            out.add(toBookmarkDto(b));
        }
        return out;
    }

    @Transactional
    public Map<String, Object> addBookmark(@NonNull UUID userId, @NonNull UUID sessionId, List<String> tags, String notes) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));
        ProblemSolvingSession session = getSession(sessionId);
        ProblemBookmark existing = bookmarkRepository.findByUser_IdAndSession_Id(userId, sessionId).orElse(null);
        if (existing != null) {
            return toBookmarkDto(existing);
        }
        String tagsJson = "[]";
        if (tags != null && !tags.isEmpty()) {
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < tags.size(); i++) {
                if (i > 0) sb.append(",");
                sb.append("\"").append(tags.get(i).replace("\"", "'")).append("\"");
            }
            sb.append("]");
            tagsJson = sb.toString();
        }
        ProblemBookmark saved = Objects.requireNonNull(bookmarkRepository.save(ProblemBookmark.builder()
                .user(user)
                .session(session)
                .tagsJson(tagsJson)
                .notes(notes)
                .build()));
        return toBookmarkDto(saved);
    }

    @Transactional
    public void removeBookmark(@NonNull UUID userId, @NonNull UUID sessionId) {
        bookmarkRepository.findByUser_IdAndSession_Id(userId, sessionId)
                .ifPresent(bookmarkRepository::delete);
    }

    @Transactional(readOnly = true)
    public boolean isBookmarked(@NonNull UUID userId, @NonNull UUID sessionId) {
        return bookmarkRepository.findByUser_IdAndSession_Id(userId, sessionId).isPresent();
    }

    private Map<String, Object> toBookmarkDto(ProblemBookmark b) {
        ProblemSolvingSession s = b.getSession();
        String finalAnswer = "";
        try {
            JsonNode root = openRouterAiService.parseJson(s.getSolutionOutputJson());
            if (root != null) {
                finalAnswer = root.path("finalAnswer").asText("");
            }
        } catch (Exception ignored) {
            // leave blank
        }
        List<String> tags = new ArrayList<>();
        try {
            JsonNode node = openRouterAiService.parseJson(b.getTagsJson());
            if (node != null && node.isArray()) {
                for (JsonNode t : node) {
                    tags.add(t.asText());
                }
            }
        } catch (Exception ignored) {
            // leave empty
        }
        Map<String, Object> dto = new LinkedHashMap<>();
        dto.put("id", b.getId());
        dto.put("sessionId", s.getId());
        dto.put("tags", tags);
        dto.put("notes", b.getNotes());
        dto.put("problem", s.getProblemInput());
        dto.put("subject", s.getSubject());
        dto.put("finalAnswer", finalAnswer.isBlank() ? null : finalAnswer);
        dto.put("status", s.getMode());
        dto.put("createdAt", b.getCreatedAt());
        return dto;
    }

    // ─── Guided / enrichment features (all AI-backed) ───────────────────

    private static final com.fasterxml.jackson.databind.ObjectMapper JSON = new com.fasterxml.jackson.databind.ObjectMapper();

    public List<Map<String,Object>> saved(String json) {
        if (json == null) return new ArrayList<>();
        try { return JSON.readValue(json, new com.fasterxml.jackson.core.type.TypeReference<>() {}); }
        catch (java.io.IOException error) { throw new IllegalStateException(error); }
    }

    @Transactional
    public Map<String,Object> grade(String questionId,String answer) {
        var session = getSession(UUID.fromString(questionId.split(":")[0]));
        var quiz = saved(session.practiceJson);
        var q = quiz.stream().filter(item -> questionId.equals(item.get("id"))).findFirst().orElseThrow(IllegalArgumentException::new);
        q.put("isCorrect",q.get("correctAnswer").equals(answer));
        q.put("userAnswer",answer);
        q.put("answeredAt",LocalDateTime.now().toString());
        session.practiceJson = JSON.valueToTree(quiz).toString();
        return q;
    }

    @Transactional
    public Map<String, Object> nextHint(@NonNull UUID id) {
        Map<String, Object> res = new LinkedHashMap<>();
        var session = getSession(id);
        session.hintCount = Math.min(3, Objects.requireNonNullElse(session.hintCount,0)+1);
        res.put("hint", hintForSession(id));
        res.put("hintNumber", session.hintCount);
        res.put("totalHintsNeeded", 3);
        res.put("isLastHint", session.hintCount == 3);
        res.put("nextHintPreview", null);
        return res;
    }

    public List<Map<String, Object>> similarProblems(@NonNull UUID id) {
        ProblemSolvingSession session = getSession(id);
        String json = openRouterAiService.chatJson(
                "You are a tutor that invents similar practice problems.",
                "Given this " + session.getSubject() + " problem:\n"
                        + OpenRouterAiService.truncate(session.getProblemInput(), 2000)
                        + "\nGenerate 3 similar practice problems. Respond as a JSON array where each item has: "
                        + "\"problem\" (string), \"difficulty\" (one of easy/medium/hard), "
                        + "\"similarity\" (short string like \"Same technique, new numbers\"), \"hint\" (one short hint).",
                0.6, 1500);
        JsonNode node = openRouterAiService.asArray(openRouterAiService.parseJson(json));
        List<Map<String, Object>> out = new ArrayList<>();
        if (node != null && node.isArray()) {
            int n = 1;
            for (JsonNode item : node) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", "similar-" + n++);
                m.put("problem", item.path("problem").asText(""));
                m.put("difficulty", item.path("difficulty").asText("medium"));
                m.put("similarity", item.path("similarity").asText(""));
                m.put("hint", item.path("hint").asText(""));
                if (!((String) m.get("problem")).isBlank()) {
                    out.add(m);
                }
                if (out.size() >= 3) {
                    break;
                }
            }
        }
        return out;
    }

    public List<Map<String, Object>> alternativeMethods(@NonNull UUID id) {
        ProblemSolvingSession session = getSession(id);
        String json = openRouterAiService.chatJson(
                "You are a tutor that shows multiple ways to solve a problem.",
                "For this " + session.getSubject() + " problem:\n"
                        + OpenRouterAiService.truncate(session.getProblemInput(), 2000)
                        + "\nSolution used:\n" + OpenRouterAiService.truncate(session.getSolutionOutputJson(), 2500)
                        + "\nDescribe 2 DIFFERENT solution methods. Respond as a JSON array where each item has: "
                        + "\"methodName\" (string), \"methodDescription\" (1-2 sentences), "
                        + "\"steps\" (array of step strings).",
                0.6, 2000);
        JsonNode node = openRouterAiService.asArray(openRouterAiService.parseJson(json));
        List<Map<String, Object>> out = new ArrayList<>();
        if (node != null && node.isArray()) {
            int n = 1;
            for (JsonNode item : node) {
                StringBuilder output = new StringBuilder();
                JsonNode steps = item.path("steps");
                if (steps.isArray()) {
                    int s = 1;
                    for (JsonNode st : steps) {
                        output.append(s++).append(". ").append(st.asText()).append("\n");
                    }
                }
                Map<String, Object> solutionSteps = new LinkedHashMap<>();
                solutionSteps.put("output", output.toString().trim());
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", "alt-" + n++);
                m.put("methodName", item.path("methodName").asText("Alternative method"));
                m.put("methodDescription", item.path("methodDescription").asText(""));
                m.put("solutionSteps", solutionSteps);
                out.add(m);
                if (out.size() >= 3) {
                    break;
                }
            }
        }
        if (out.isEmpty()) {
            Map<String, Object> solutionSteps = new LinkedHashMap<>();
            solutionSteps.put("output", "Re-read the problem and try solving it backwards from the desired result.");
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", "alt-1");
            m.put("methodName", "Work backwards");
            m.put("methodDescription", "Start from the desired answer and reverse each operation.");
            m.put("solutionSteps", solutionSteps);
            out.add(m);
        }
        return out;
    }

    @Transactional
    public List<Map<String, Object>> practiceQuiz(@NonNull UUID id, int count) {
        ProblemSolvingSession session = getSession(id);
        int n = Math.min(Math.max(count, 1), 10);
        String json = openRouterAiService.chatJson(
                "You are a tutor that writes practice quiz questions. "
                        + "Vary the position of the correct option randomly across questions — it must NOT always be the first option.",
                "Based on this " + session.getSubject() + " problem:\n"
                        + OpenRouterAiService.truncate(session.getProblemInput(), 2000)
                        + "\nWrite " + n + " multiple-choice practice questions testing the same skills. "
                        + "Respond as a JSON array where each item has: \"question\" (string), "
                        + "\"options\" (array of 4 strings), \"correctAnswer\" (exact text of the correct option), "
                        + "\"explanation\" (1 sentence), \"difficulty\" (easy/medium/hard).",
                0.6, 2500);
        JsonNode node = openRouterAiService.asArray(openRouterAiService.parseJson(json));
        List<Map<String, Object>> out = new ArrayList<>();
        if (node != null && node.isArray()) {
            for (JsonNode item : node) {
                JsonNode options = item.path("options");
                if (!options.isArray() || options.size() < 2) {
                    continue;
                }
                List<String> opts = new ArrayList<>();
                for (JsonNode o : options) {
                    opts.add(o.asText());
                }
                // The correct answer must be one of the options — never silently
                // default to the first one (which made "A" always right).
                String correct = item.path("correctAnswer").asText("").trim();
                String matched = null;
                for (String o : opts) {
                    if (o.equals(correct) || o.equalsIgnoreCase(correct)) {
                        matched = o;
                        break;
                    }
                }
                if (matched == null) {
                    continue;
                }
                // Shuffle so the correct answer lands at a random position.
                Collections.shuffle(opts);
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", id + ":" + UUID.randomUUID());
                m.put("question", item.path("question").asText("Untitled question"));
                m.put("questionType", "mcq");
                m.put("options", opts);
                m.put("correctAnswer", matched);
                m.put("explanation", item.path("explanation").asText(""));
                m.put("difficulty", item.path("difficulty").asText("medium"));
                m.put("userAnswer", null);
                m.put("isCorrect", null);
                m.put("answeredAt", null);
                out.add(m);
                if (out.size() >= n) {
                    break;
                }
            }
        }
        if (out.isEmpty()) throw new IllegalStateException("Could not generate practice questions");
        session.practiceJson = JSON.valueToTree(out).toString();
        return out;
    }

    public Map<String, Object> explainAtLevel(@NonNull UUID id, String level) {
        ProblemSolvingSession session = getSession(id);
        String lv = (level == null || level.isBlank()) ? "simple" : level;
        String explanation = openRouterAiService.chat(
                "You are a tutor that adapts explanations to the requested level. " + STYLE_RULES,
                "Explain the solution to this " + session.getSubject() + " problem at '" + lv + "' level:\n"
                        + OpenRouterAiService.truncate(session.getProblemInput(), 2000)
                        + "\nSolution:\n" + OpenRouterAiService.truncate(session.getSolutionOutputJson(), 3000),
                0.6, 1500);
        if (explanation == null) {
            explanation = "Review each solution step above carefully; every step builds on the previous one.";
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("level", lv);
        res.put("explanation", explanation);
        return res;
    }

    public Map<String, Object> conceptMap(@NonNull UUID id) {
        ProblemSolvingSession session = getSession(id);
        String json = openRouterAiService.chatJson(
                "You are a tutor that maps out concept dependencies.",
                "For this " + session.getSubject() + " problem:\n"
                        + OpenRouterAiService.truncate(session.getProblemInput(), 2000)
                        + "\nRespond as JSON with: \"centralTopic\" (string), "
                        + "\"prerequisites\" (array of {name, description, difficulty}), "
                        + "\"currentConcepts\" (array of {name, description, importance}), "
                        + "\"nextConcepts\" (array of {name, description, difficulty}), "
                        + "\"relatedConcepts\" (array of {name, description, relationship}).",
                0.5, 2000);
        JsonNode node = openRouterAiService.parseJson(json);
        Map<String, Object> fallback = new LinkedHashMap<>();
        fallback.put("centralTopic", session.getSubject());
        fallback.put("prerequisites", new ArrayList<>());
        fallback.put("currentConcepts", new ArrayList<>());
        fallback.put("nextConcepts", new ArrayList<>());
        fallback.put("relatedConcepts", new ArrayList<>());
        if (node == null || !node.isObject()) {
            return fallback;
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("centralTopic", node.path("centralTopic").asText(session.getSubject()));
        res.put("prerequisites", toObjectList(node.path("prerequisites")));
        res.put("currentConcepts", toObjectList(node.path("currentConcepts")));
        res.put("nextConcepts", toObjectList(node.path("nextConcepts")));
        res.put("relatedConcepts", toObjectList(node.path("relatedConcepts")));
        return res;
    }

    public List<Map<String, Object>> formulaCards(@NonNull UUID id) {
        ProblemSolvingSession session = getSession(id);
        String json = openRouterAiService.chatJson(
                "You are a tutor that creates formula flashcards.",
                "For this " + session.getSubject() + " problem:\n"
                        + OpenRouterAiService.truncate(session.getProblemInput(), 2000)
                        + "\nList the key formulas involved. Respond as a JSON array where each item has: "
                        + "\"front\" (formula name), \"back\" (the formula plus one-line meaning), \"category\" (string).",
                0.5, 1500);
        JsonNode node = openRouterAiService.asArray(openRouterAiService.parseJson(json));
        List<Map<String, Object>> out = new ArrayList<>();
        if (node != null && node.isArray()) {
            for (JsonNode item : node) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("front", item.path("front").asText(""));
                m.put("back", item.path("back").asText(""));
                m.put("category", item.path("category").asText("General"));
                m.put("subject", session.getSubject());
                if (!((String) m.get("front")).isBlank()) {
                    out.add(m);
                }
            }
        }
        return out;
    }

    public Map<String, Object> graphData(@NonNull UUID id) {
        var problem = getSession(id).getProblemInput();
        var match = java.util.regex.Pattern.compile("(?i)(?:y|f\\(x\\))\\s*=\\s*([0-9x+*/^(). \\-]{1,120})(?:$|[?,;\\n])").matcher(problem);
        if (match.find() && match.group(1).toLowerCase().contains("x")) {
            String expression = match.group(1).trim().toLowerCase().replaceAll("(?<=[0-9])x","*x");
            return Map.of("canPlot",true,"plotType","function","functions",List.of(Map.of("expression",expression,"label","y = "+expression)),
                    "xRange",List.of(-10,10),"yRange",List.of(-10,10),"specialPoints",List.of(),"gridLines",true);
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("canPlot", false);
        res.put("plotType", "none");
        res.put("functions", new ArrayList<>());
        res.put("xRange", List.of(-10, 10));
        res.put("yRange", List.of(-10, 10));
        res.put("specialPoints", new ArrayList<>());
        res.put("gridLines", true);
        res.put("message", "Automatic plotting is not available for this problem.");
        return res;
    }

    public Map<String, Object> narration(@NonNull UUID id) {
        ProblemSolvingSession session = getSession(id);
        String narration = openRouterAiService.chat(
                "You are a tutor that narrates solutions aloud in one flowing paragraph.",
                "Narrate the solution to this " + session.getSubject() + " problem in 3-5 sentences, "
                        + "suitable for reading aloud:\n" + OpenRouterAiService.truncate(session.getProblemInput(), 2000)
                        + "\nSolution:\n" + OpenRouterAiService.truncate(session.getSolutionOutputJson(), 3000),
                0.6, 800);
        if (narration == null) {
            narration = "Work through each solution step in order to solve " + session.getProblemInput();
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("narration", narration);
        res.put("language", "en");
        return res;
    }

    private List<Map<String, Object>> toObjectList(JsonNode array) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (array != null && array.isArray()) {
            for (JsonNode item : array) {
                if (item.isObject()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    item.fields().forEachRemaining(e -> m.put(e.getKey(), e.getValue().asText()));
                    out.add(m);
                }
            }
        }
        return out;
    }
}
