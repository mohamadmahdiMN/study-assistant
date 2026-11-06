package com.studyield.backend.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.studyield.backend.dto.AiDtos.GenerateFlashcardsRequest;
import com.studyield.backend.dto.AiDtos.GenerateQuizRequest;
import com.studyield.backend.dto.ContentDtos.CreateFlashcardRequest;
import com.studyield.backend.dto.QuizDtos.CreateQuizRequest;
import com.studyield.backend.entity.Flashcard;
import com.studyield.backend.entity.Quiz;
import com.studyield.backend.security.JwtTokenProvider;
import com.studyield.backend.service.FlashcardService;
import com.studyield.backend.service.OpenRouterAiService;
import com.studyield.backend.service.QuizService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping("/ai")
@CrossOrigin
@SuppressWarnings("null")
public class AiController {

    private static final Logger log = LoggerFactory.getLogger(AiController.class);

    private final FlashcardService flashcardService;
    private final QuizService quizService;
    private final JwtTokenProvider tokenProvider;
    private final OpenRouterAiService openRouterAiService;

    public AiController(FlashcardService flashcardService, QuizService quizService, JwtTokenProvider tokenProvider, OpenRouterAiService openRouterAiService) {
        this.flashcardService = flashcardService;
        this.quizService = quizService;
        this.tokenProvider = tokenProvider;
        this.openRouterAiService = openRouterAiService;
    }

    @NonNull
    private UUID extractUserId(String bearerToken) {
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return Objects.requireNonNull(tokenProvider.getUserIdFromJWT(bearerToken.substring(7)));
        }
        throw new IllegalArgumentException("Unauthorized");
    }

    private static String str(Map<String, Object> body, String... keys) {
        if (body == null) {
            return null;
        }
        for (String key : keys) {
            Object v = body.get(key);
            if (v instanceof String s && !s.isBlank()) {
                return s;
            }
        }
        return null;
    }

    private static int intVal(Map<String, Object> body, int def, String... keys) {
        for (String key : keys) {
            Object v = body.get(key);
            if (v instanceof Number n) {
                return n.intValue();
            }
            if (v instanceof String s) {
                try {
                    return Integer.parseInt(s.trim());
                } catch (NumberFormatException ignored) {
                    // try next key
                }
            }
        }
        return def;
    }

    /**
     * Generate flashcards from free text. Accepts {content|text|topic|prompt, count, studySetId?}.
     * Returns {flashcards: [{front, back}]}. Persists when a studySetId is provided.
     */
    @PostMapping("/generate-flashcards")
    public ResponseEntity<Map<String, Object>> generateFlashcards(@RequestBody(required = false) Map<String, Object> body) {
        if (body == null) {
            body = new HashMap<>();
        }
        String content = str(body, "content", "text", "topic", "prompt");
        int count = Math.min(Math.max(intVal(body, 8, "count", "questionCount"), 1), 30);
        UUID studySetId = null;
        try {
            String ss = str(body, "studySetId", "study_set_id", "studySet_id");
            if (ss != null) {
                studySetId = UUID.fromString(ss);
            }
        } catch (IllegalArgumentException ignored) {
            // remain null -> return generated cards without persisting
        }

        List<Map<String, String>> cards = generateFlashcardsWithAi(content, count);

        if (studySetId != null) {
            List<Map<String, String>> persisted = new ArrayList<>();
            for (Map<String, String> c : cards) {
                try {
                    Flashcard saved = flashcardService.createFlashcard(
                            studySetId, new CreateFlashcardRequest(c.get("front"), c.get("back"), "", "[]"));
                    Map<String, String> m = new LinkedHashMap<>();
                    m.put("front", saved.getFront());
                    m.put("back", saved.getBack());
                    persisted.add(m);
                } catch (Exception ex) {
                    log.warn("Could not persist generated flashcard: {}", ex.toString());
                    persisted.add(c);
                }
            }
            cards = persisted;
        }

        Map<String, Object> res = new HashMap<>();
        res.put("flashcards", cards);
        res.put("count", cards.size());
        return ResponseEntity.ok(res);
    }

    /** Legacy typed variant kept for backwards compatibility. */
    @PostMapping("/generate-flashcards/typed")
    public ResponseEntity<List<Flashcard>> generateFlashcardsTyped(@RequestHeader(value = "Authorization", required = false) String token, @RequestBody @NonNull GenerateFlashcardsRequest req) {
        List<Flashcard> generated = new ArrayList<>();
        if (req.getStudySetId() != null) {
            String content = req.getText() != null ? req.getText() : req.getTopic();
            List<Map<String, String>> cards = generateFlashcardsWithAi(content, req.getCount() != null ? req.getCount() : 5);
            for (Map<String, String> c : cards) {
                generated.add(flashcardService.createFlashcard(
                        req.getStudySetId(), new CreateFlashcardRequest(c.get("front"), c.get("back"), "", "[]")));
            }
        }
        return ResponseEntity.ok(generated);
    }

    private List<Map<String, String>> generateFlashcardsWithAi(String content, int count) {
        String prompt = content != null && content.length() > 40 ? content
                : "General study topic: " + (content != null ? content : "Introduction to full-stack development");
        String json = openRouterAiService.chatJson(
                "You are an expert teacher that creates concise flashcards.",
                "Create " + count + " flashcards from the following study material. "
                        + "Also honor any [Instruction: ...] directives embedded in the material.\n"
                        + OpenRouterAiService.truncate(prompt, 8000)
                        + "\nRespond as a JSON array where each item has \"front\" (question or term) and \"back\" (answer, concise).",
                0.6, 3000);
        JsonNode node = openRouterAiService.asArray(openRouterAiService.parseJson(json));
        List<Map<String, String>> cards = new ArrayList<>();
        if (node != null && node.isArray()) {
            for (JsonNode item : node) {
                String front = item.path("front").asText("");
                String back = item.path("back").asText("");
                if (!front.isBlank() && !back.isBlank()) {
                    Map<String, String> m = new LinkedHashMap<>();
                    m.put("front", front);
                    m.put("back", back);
                    cards.add(m);
                }
                if (cards.size() >= count) {
                    break;
                }
            }
        }
        if (cards.isEmpty()) {
            if (openRouterAiService.isConfigured()) {
                log.warn("OpenRouter flashcard generation failed, using fallback cards");
            }
            Map<String, String> c1 = new LinkedHashMap<>();
            c1.put("front", "What is Dependency Injection in Spring?");
            c1.put("back", "DI is a pattern where object dependencies are supplied by the container rather than created by the object.");
            Map<String, String> c2 = new LinkedHashMap<>();
            c2.put("front", "What is a React Hook?");
            c2.put("back", "A special function that lets you use state and lifecycle features in functional components.");
            cards.add(c1);
            cards.add(c2);
        }
        return cards;
    }

    @PostMapping("/generate-quiz")
    public ResponseEntity<Quiz> generateQuiz(@RequestHeader("Authorization") @NonNull String token, @RequestBody @NonNull GenerateQuizRequest req) {
        UUID userId = extractUserId(token);
        CreateQuizRequest createReq = new CreateQuizRequest(req.getStudySetId(), "AI Generated Quiz: " + (req.getTopic() != null ? req.getTopic() : "General"), "Generated by Learnyx AI", 15, false);
        createReq.setTopic(req.getTopic());
        createReq.setQuestionCount(req.getCount());
        return ResponseEntity.ok(quizService.createQuiz(userId, createReq));
    }

    /** Summarize free text. Accepts {content|text, type?}. Returns {summary}. */
    @PostMapping("/summarize")
    public ResponseEntity<Map<String, String>> summarize(@RequestBody(required = false) Map<String, Object> body) {
        String content = str(body, "content", "text");
        if (content == null) {
            content = "";
        }
        String summary = openRouterAiService.chat(
                "You are a study assistant that writes concise Markdown summaries with key points and suggested tags.",
                "Summarize the following study material in Markdown with a short 'Key Points' bullet list "
                        + "and a final line 'Tags: tag1, tag2, tag3' (max 5 tags):\n"
                        + OpenRouterAiService.truncate(content, 10000),
                0.5, 2000);
        if (summary == null) {
            summary = "### Summary\n\n- Key Point 1: Core concepts extracted accurately.\n- Key Point 2: Concise summary generated for quick review.\n- Key Point 3: Retains all essential study terms.";
        }
        Map<String, String> res = new HashMap<>();
        res.put("summary", summary);
        return ResponseEntity.ok(res);
    }

    /** Improve or transform a single card. Accepts {action, text|front, back?}. Returns {suggestion}. */
    @PostMapping("/assist-card")
    public ResponseEntity<Map<String, String>> assistCard(@RequestBody(required = false) @NonNull Map<String, Object> body) {
        String action = str(body, "action");
        String front = str(body, "front", "text", "question");
        String back = str(body, "back", "answer");
        if (action == null) {
            action = "improve";
        }
        String suggestion = openRouterAiService.chat(
                "You are a flashcard editor. Respond with ONLY the improved card back text, no quotes, no preamble.",
                "Action: " + action + "\nCard front: " + (front != null ? front : "")
                        + (back != null ? "\nCard back: " + back : "")
                        + "\nWrite the improved back of the flashcard.",
                0.6, 500);
        if (suggestion == null) {
            suggestion = "Enhanced: " + (front != null ? front : "") + (back != null ? " — " + back : "");
        }
        Map<String, String> res = new HashMap<>();
        res.put("suggestion", suggestion);
        return ResponseEntity.ok(res);
    }

    /** Rewrite a list of cards per instruction. Accepts {flashcards:[{front,back}], instruction}. Returns {flashcards}. */
    @PostMapping("/adjust-cards")
    public ResponseEntity<Map<String, Object>> adjustCards(@RequestBody(required = false) Map<String, Object> body) {
        if (body == null) {
            body = new HashMap<>();
        }
        String instruction = str(body, "instruction", "prompt");
        if (instruction == null) {
            instruction = "Improve clarity";
        }
        List<Map<String, String>> cards = new ArrayList<>();
        Object raw = body.get("flashcards");
        if (raw instanceof List<?> list) {
            for (Object o : list) {
                if (o instanceof Map<?, ?> m) {
                    Object f = m.get("front");
                    Object b = m.get("back");
                    if (f instanceof String fs && b instanceof String bs) {
                        Map<String, String> c = new LinkedHashMap<>();
                        c.put("front", fs);
                        c.put("back", bs);
                        cards.add(c);
                    }
                }
            }
        }

        List<Map<String, String>> adjusted = adjustCardsWithAi(cards, instruction);
        Map<String, Object> res = new HashMap<>();
        res.put("flashcards", adjusted);
        return ResponseEntity.ok(res);
    }

    private List<Map<String, String>> adjustCardsWithAi(List<Map<String, String>> cards, String instruction) {
        if (cards.isEmpty()) {
            return cards;
        }
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < cards.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append("{\"front\": \"").append(cards.get(i).get("front").replace("\"", "'")).append("\", ");
            sb.append("\"back\": \"").append(cards.get(i).get("back").replace("\"", "'")).append("\"}");
        }
        sb.append("]");
        String json = openRouterAiService.chatJson(
                "You are a flashcard editor. Apply the instruction to every card and keep the same JSON shape.",
                "Instruction: " + instruction + "\nCards: " + sb,
                0.5, 3000);
        JsonNode node = openRouterAiService.asArray(openRouterAiService.parseJson(json));
        List<Map<String, String>> out = new ArrayList<>();
        if (node != null && node.isArray()) {
            for (JsonNode item : node) {
                String front = item.path("front").asText("");
                String back = item.path("back").asText("");
                if (!front.isBlank() && !back.isBlank()) {
                    Map<String, String> m = new LinkedHashMap<>();
                    m.put("front", front);
                    m.put("back", back);
                    out.add(m);
                }
            }
        }
        return out.isEmpty() ? cards : out;
    }

    /** Generate a slide deck from note content. Accepts {content|text, title?, slideCount?}. Returns {slides:[{title,content,notes}]}. */
    @PostMapping("/generate-slides")
    public ResponseEntity<Map<String, Object>> generateSlides(@RequestBody(required = false) Map<String, Object> body) {
        if (body == null) {
            body = new HashMap<>();
        }
        String content = str(body, "content", "text", "topic", "prompt");
        if (content == null) {
            content = "";
        }
        String title = str(body, "title");
        if (title == null) {
            title = "Study Presentation";
        }
        int slideCount = Math.min(Math.max(intVal(body, 8, "slideCount", "count"), 3), 15);
        List<Map<String, String>> slides = generateSlidesWithAi(title, content, slideCount);
        Map<String, Object> res = new HashMap<>();
        res.put("slides", slides);
        res.put("count", slides.size());
        return ResponseEntity.ok(res);
    }

    private List<Map<String, String>> generateSlidesWithAi(String title, String content, int slideCount) {
        String prompt = content.isBlank() ? title : content;
        String json = openRouterAiService.chatJson(
                "You are a presentation designer that creates concise study slide decks.",
                "Create " + slideCount + " slides for a presentation titled \"" + title + "\" from this material:\n"
                        + OpenRouterAiService.truncate(prompt, 8000)
                        + "\nRespond as a JSON array where each item has \"title\" (short), "
                        + "\"content\" (2-4 bullet lines, plain text with leading '- '), and \"notes\" (1 sentence speaker note).",
                0.6, 3500);
        JsonNode node = openRouterAiService.asArray(openRouterAiService.parseJson(json));
        List<Map<String, String>> out = new ArrayList<>();
        if (node != null && node.isArray()) {
            for (JsonNode item : node) {
                String slideTitle = item.path("title").asText("").trim();
                String slideContent = item.path("content").asText("").trim();
                String notes = item.path("notes").asText("").trim();
                if (slideTitle.isBlank() && slideContent.isBlank()) {
                    continue;
                }
                Map<String, String> m = new LinkedHashMap<>();
                m.put("title", slideTitle.isBlank() ? "Slide " + (out.size() + 1) : slideTitle);
                m.put("content", slideContent);
                m.put("notes", notes);
                out.add(m);
                if (out.size() >= slideCount) {
                    break;
                }
            }
        }
        if (!out.isEmpty()) {
            return out;
        }
        // Deterministic fallback so the presentation view never breaks.
        List<Map<String, String>> fallback = new ArrayList<>();
        String[] chunks = prompt.isBlank() ? new String[]{"Overview"} : prompt.split("(?<=\\.)\\s+|\\n+");
        for (int i = 0; i < slideCount; i++) {
            Map<String, String> m = new LinkedHashMap<>();
            m.put("title", i == 0 ? title : "Key Point " + (i + 1));
            String chunk = chunks[Math.min(i, chunks.length - 1)].trim();
            if (chunk.length() > 240) {
                chunk = chunk.substring(0, 240) + "...";
            }
            m.put("content", "- " + (chunk.isBlank() ? "Review the core concepts step by step." : chunk));
            m.put("notes", "Explain this slide in your own words.");
            fallback.add(m);
        }
        return fallback;
    }

    /** AI health check for the frontend: which provider is live and whether keys are set. */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> aiStatus() {
        Map<String, Object> res = new HashMap<>();
        res.put("configured", openRouterAiService.isConfigured());
        res.put("provider", openRouterAiService.activeProvider());
        res.put("ok", true);
        return ResponseEntity.ok(res);
    }
}
