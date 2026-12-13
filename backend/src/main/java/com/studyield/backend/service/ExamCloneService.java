package com.studyield.backend.service;

import com.studyield.backend.security.ResourceAccess;

import com.fasterxml.jackson.databind.JsonNode;
import com.studyield.backend.dto.ExamDtos.CreateExamCloneRequest;
import com.studyield.backend.dto.ExamDtos.SubmitExamAttemptRequest;
import com.studyield.backend.entity.ExamAttempt;
import com.studyield.backend.entity.ExamClone;
import com.studyield.backend.entity.ExamQuestion;
import com.studyield.backend.entity.User;
import com.studyield.backend.repository.ExamAttemptRepository;
import com.studyield.backend.repository.ExamCloneRepository;
import com.studyield.backend.repository.ExamQuestionRepository;
import com.studyield.backend.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.web.multipart.MultipartFile;

@Service
@SuppressWarnings("null")
public class ExamCloneService {

    private static final Logger log = LoggerFactory.getLogger(ExamCloneService.class);

    private final ExamCloneRepository examCloneRepository;
    private final ExamQuestionRepository examQuestionRepository;
    @org.springframework.beans.factory.annotation.Autowired
    private com.studyield.backend.repository.ExamBookmarkRepository bookmarks;
    private final ExamAttemptRepository examAttemptRepository;
    @org.springframework.beans.factory.annotation.Autowired private NotificationService notifications;
    private final UserRepository userRepository;
    private final OpenRouterAiService openRouterAiService;

    public ExamCloneService(ExamCloneRepository examCloneRepository, ExamQuestionRepository examQuestionRepository, ExamAttemptRepository examAttemptRepository, UserRepository userRepository, OpenRouterAiService openRouterAiService) {
        this.examCloneRepository = examCloneRepository;
        this.examQuestionRepository = examQuestionRepository;
        this.examAttemptRepository = examAttemptRepository;
        this.userRepository = userRepository;
        this.openRouterAiService = openRouterAiService;
    }

    @Transactional(readOnly = true)
    public List<ExamClone> getUserExams(@NonNull UUID userId) {
        return examCloneRepository.findByUser_IdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public ExamClone getExam(@NonNull UUID id) {
        ExamClone resource = examCloneRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Exam not found with ID: " + id));
        ResourceAccess.requireOwner(resource.getUser().getId());
        return resource;
    }

    @Transactional(readOnly = true)
    public List<ExamQuestion> getExamQuestions(@NonNull UUID examId) {
        getExam(examId);
        return examQuestionRepository.findByExamClone_IdOrderByQuestionNumberAsc(examId);
    }

    @Transactional
    public ExamClone createExamClone(@NonNull UUID userId, @NonNull CreateExamCloneRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));

        String title = (req.getTitle() != null && !req.getTitle().isBlank())
                ? req.getTitle()
                : "Practice Exam: " + req.effectiveTopic();

        ExamClone exam = ExamClone.builder()
                .user(user)
                .title(title)
                .targetExam(req.effectiveTopic())
                .description(OpenRouterAiService.truncate(req.effectiveSourceText(), 1500))
                .fullExamStructureJson(OpenRouterAiService.truncate(req.effectiveSourceText(), 12000))
                .difficultyLevel(req.getDifficulty() != null ? req.getDifficulty() : "medium")
                .totalQuestions(req.getQuestionCount() != null ? req.getQuestionCount() : 5)
                .timeLimitMinutes(req.getTimeLimitMinutes() != null ? req.getTimeLimitMinutes() : 60)
                .build();

        ExamClone savedExam = Objects.requireNonNull(examCloneRepository.save(exam));

        // File-mode uploads defer generation until the PDF text is extracted on upload.
        if (req.getDeferGeneration()) {
            return savedExam;
        }

        int count = Math.min(Math.max(exam.getTotalQuestions() != null ? exam.getTotalQuestions() : 5, 1), 20);
        List<GeneratedExamQuestion> generated = generateQuestionsWithAi(req.effectiveTopic(), req.effectiveSourceText(), req.getDifficulty(), count);

        savedExam.setTotalQuestions(generated.size());
        int n = 1;
        for (GeneratedExamQuestion g : generated) {
            addExamQuestion(savedExam, n++, g.question, g.optionsJson, g.correctAnswer, g.explanation);
        }

        return savedExam;
    }

    private void addExamQuestion(@NonNull ExamClone exam, int questionNum, String q, String opts, String ans, String exp) {
        ExamQuestion question = ExamQuestion.builder()
                .examClone(exam)
                .questionNumber(questionNum)
                .questionText(q)
                .optionsJson(opts)
                .correctAnswer(ans)
                .explanation(exp)
                .points(1)
                .build();
        examQuestionRepository.save(question);
    }

    private static class GeneratedExamQuestion {
        String question;
        String optionsJson;
        String correctAnswer;
        String explanation;
    }

    private List<GeneratedExamQuestion> generateQuestionsWithAi(String topic, String sourceText, String difficulty, int count) {
        return generateQuestionsWithAi(topic, sourceText, difficulty, count, List.of());
    }

    private List<GeneratedExamQuestion> generateQuestionsWithAi(String topic, String sourceText, String difficulty, int count, List<String> focusTopics) {
        String safeTopic = topic != null && !topic.isBlank() ? topic.trim() : "General";
        // Topic-grounded fallback so a failed AI call never shows unrelated stub questions.
        List<GeneratedExamQuestion> fallback = sampleQuestions(safeTopic);
        while (fallback.size() > count) {
            fallback.remove(fallback.size() - 1);
        }

        String material = OpenRouterAiService.truncate(sourceText != null ? sourceText : safeTopic, 12000);
        StringBuilder userPrompt = new StringBuilder();
        userPrompt.append("Write ").append(count).append(" exam-style multiple-choice questions about: ").append(safeTopic);
        if (difficulty != null && !difficulty.isBlank() && !"match_original".equalsIgnoreCase(difficulty.trim())) {
            userPrompt.append(" (difficulty: ").append(difficulty.trim()).append(")");
        }
        if (focusTopics != null && !focusTopics.isEmpty()) {
            userPrompt.append(". Focus especially on these topics: ").append(String.join(", ", focusTopics));
        }
        userPrompt.append(". Every question and its correct answer MUST be directly answerable from the material below. "
                + "Do not invent facts outside of it.\nMaterial:\n").append(material)
                .append("\nRespond as a JSON array where each item has: \"question\" (string), "
                        + "\"options\" (array of exactly 4 strings), \"correctAnswer\" (the exact text of the correct option), "
                        + "\"explanation\" (1-2 sentences).");
        String json = openRouterAiService.chatJson(
                "You are an expert exam author that writes realistic practice exam questions grounded ONLY in the provided material. "
                        + "Style rules (mandatory): plain text only — no markdown, no bold, no headings, no code fences, no emojis; "
                        + "each question is ONE clear sentence of 8-25 words ending with a question mark; "
                        + "each option is 1-10 words in sentence case with no letter prefix (no \"A)\"/\"A.\") and no trailing period; "
                        + "the 4 options must be similar in length and all plausible; exactly one option is correct; "
                        + "vary the position of the correct option randomly across questions — it must NOT always be the first option; "
                        + "the explanation is 1-2 short sentences in a friendly tutor tone, plain text, no markdown.",
                userPrompt.toString());
        JsonNode node = openRouterAiService.asArray(openRouterAiService.parseJson(json));
        if (node == null || !node.isArray() || node.isEmpty()) {
            if (openRouterAiService.isConfigured()) {
                log.warn("OpenRouter exam generation failed, using sample questions");
            }
            return fallback;
        }

        List<GeneratedExamQuestion> out = new ArrayList<>();
        for (JsonNode item : node) {
            try {
                JsonNode options = item.path("options");
                if (!options.isArray() || options.size() < 2) {
                    continue;
                }
                List<String> opts = new ArrayList<>();
                for (JsonNode o : options) {
                    String cleaned = cleanOption(o.asText(""));
                    if (!cleaned.isBlank()) {
                        // Keep in sync with the JSON encoding below (double quotes -> single).
                        opts.add(cleaned.replace("\"", "'"));
                    }
                }
                // De-duplicate options case-insensitively to avoid "sloppy" repeats.
                List<String> deduped = new ArrayList<>();
                for (String o : opts) {
                    boolean dup = false;
                    for (String d : deduped) {
                        if (d.equalsIgnoreCase(o)) { dup = true; break; }
                    }
                    if (!dup) deduped.add(o);
                }
                opts = deduped;
                if (opts.size() < 2) {
                    continue;
                }
                while (opts.size() > 4) {
                    opts.remove(opts.size() - 1);
                }
                GeneratedExamQuestion g = new GeneratedExamQuestion();
                String correct = cleanOption(item.path("correctAnswer").asText("")).replace("\"", "'");
                if (correct.isBlank() && item.path("correctAnswerIndex").isInt()) {
                    int idx = item.path("correctAnswerIndex").asInt(0);
                    if (idx >= 0 && idx < opts.size()) {
                        correct = opts.get(idx);
                    }
                }
                // Guard: the correct answer must be one of the options (exact or case-insensitive match).
                if (correct.isBlank()) {
                    continue;
                }
                String matched = null;
                for (String o : opts) {
                    if (o.equals(correct) || o.equalsIgnoreCase(correct.trim())) {
                        matched = o;
                        break;
                    }
                }
                if (matched == null) {
                    // Accept a numeric answer like "2" meaning the 2nd option.
                    try {
                        int idx = Integer.parseInt(correct.trim()) - 1;
                        if (idx >= 0 && idx < opts.size()) {
                            matched = opts.get(idx);
                        }
                    } catch (NumberFormatException ignored) {
                        // fall through to skip
                    }
                }
                if (matched == null) {
                    log.warn("Skipping AI exam question with unmatched correctAnswer: {}", correct);
                    continue;
                }
                g.correctAnswer = matched;
                // Shuffle so the correct answer lands at a random position instead of
                // inheriting the model's first-option bias (which made "A" always right).
                Collections.shuffle(opts);
                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < opts.size(); i++) {
                    if (i > 0) sb.append(", ");
                    sb.append("\"").append(opts.get(i).replace("\"", "'")).append("\"");
                }
                sb.append("]");
                g.optionsJson = sb.toString();
                String qText = cleanQuestionText(item.path("question").asText(""));
                if (qText.isBlank()) {
                    continue;
                }
                g.question = qText;
                g.explanation = cleanExplanation(item.path("explanation").asText(""));
                out.add(g);
            } catch (Exception ex) {
                log.warn("Skipping malformed AI exam question: {}", ex.toString());
            }
            if (out.size() >= count) {
                break;
            }
        }
        return out.isEmpty() ? fallback : out;
    }

    /**
     * Strip AI formatting noise (markdown, numbering, letter prefixes, extra
     * whitespace) so questions render as one neat sentence in the UI.
     */
    static String cleanQuestionText(String raw) {
        if (raw == null) return "";
        String t = raw.trim()
                .replace("```", "")
                .replaceAll("\\*\\*(.+?)\\*\\*", "$1")
                .replaceAll("__(.+?)__", "$1")
                .replaceAll("`(.+?)`", "$1")
                .replaceAll("(?m)^#{1,6}\\s*", "")
                .replaceAll("(?m)^\\s*(Q\\d+\\s*[:.\\-]?\\s*|Question\\s*\\d+\\s*[:.\\-]?\\s*|\\d+[\\).\u2010\\-:\\]]\\s*|[-*\u2022]\\s+)", "")
                .replaceAll("[ \\t\\x0B\\f\\r]+", " ")
                .replaceAll("\\s+([?.!,:;])", "$1")
                .trim();
        if (t.length() >= 2 && ((t.startsWith("\"") && t.endsWith("\"")) || (t.startsWith("'") && t.endsWith("'")))) {
            t = t.substring(1, t.length() - 1).trim();
        }
        if (t.length() > 300) {
            t = t.substring(0, 297).trim();
            t = t.replaceAll("[\\s,;:]+$", "");
        }
        if (!t.isEmpty()) {
            t = Character.toUpperCase(t.charAt(0)) + t.substring(1);
        }
        if (!t.isEmpty() && "?.!".indexOf(t.charAt(t.length() - 1)) < 0) {
            t = t + "?";
        }
        return t;
    }

    /** Options are short labels: no letter prefix, no trailing period, capped length. */
    static String cleanOption(String raw) {
        if (raw == null) return "";
        String t = raw.trim()
                .replace("```", "")
                .replaceAll("\\*\\*(.+?)\\*\\*", "$1")
                .replaceAll("__(.+?)__", "$1")
                .replaceAll("`(.+?)`", "$1")
                .replaceAll("(?m)^#{1,6}\\s*", "")
                .replaceAll("^\\s*[A-Da-d][\\).\u2010\\-:\\]]\\s*", "")
                .replaceAll("^\\s*(Option\\s*[A-Da-d1-4]\\s*[:.\\-]?\\s*|\\d+[\\).\u2010\\-:\\]]\\s*|[-*\u2022]\\s+)", "")
                .replaceAll("[ \\t\\x0B\\f\\r]+", " ")
                .trim();
        if (t.length() >= 2 && ((t.startsWith("\"") && t.endsWith("\"")) || (t.startsWith("'") && t.endsWith("'")))) {
            t = t.substring(1, t.length() - 1).trim();
        }
        t = t.replaceAll("[.]+$", "").trim();
        if (t.length() > 140) {
            t = t.substring(0, 137).trim().replaceAll("[\\s,;:]+$", "") + "...";
        }
        if (!t.isEmpty()) {
            t = Character.toUpperCase(t.charAt(0)) + t.substring(1);
        }
        return t;
    }

    /** Explanations are 1-2 plain sentences ending with a period. */
    static String cleanExplanation(String raw) {
        if (raw == null) return "";
        String t = raw.trim()
                .replace("```", "")
                .replaceAll("\\*\\*(.+?)\\*\\*", "$1")
                .replaceAll("__(.+?)__", "$1")
                .replaceAll("`(.+?)`", "$1")
                .replaceAll("(?m)^#{1,6}\\s*", "")
                .replaceAll("[ \\t\\x0B\\f\\r]+", " ")
                .replaceAll("\\s+([?.!,:;])", "$1")
                .trim();
        // Keep at most 2 sentences so cards stay tidy.
        String[] sentences = t.split("(?<=[?.!])\\s+");
        if (sentences.length > 2) {
            t = (sentences[0] + " " + sentences[1]).trim();
        }
        if (t.length() > 400) {
            t = t.substring(0, 397).trim().replaceAll("[\\s,;:]+$", "") + "...";
        }
        if (!t.isEmpty()) {
            t = Character.toUpperCase(t.charAt(0)) + t.substring(1);
            if (".!?".indexOf(t.charAt(t.length() - 1)) < 0) {
                t = t + ".";
            }
        }
        return t;
    }

    private static String generationSource(ExamClone exam, String fallbackTopic) {
        if (exam.getFullExamStructureJson() != null && !exam.getFullExamStructureJson().isBlank()) {
            return exam.getFullExamStructureJson();
        }
        if (exam.getDescription() != null && !exam.getDescription().isBlank()) {
            return exam.getDescription();
        }
        return fallbackTopic != null ? fallbackTopic : "General";
    }

    private List<GeneratedExamQuestion> sampleQuestions(String topic) {
        String t = topic != null && !topic.isBlank() ? topic.trim() : "General";
        String shortTopic = t.length() > 60 ? t.substring(0, 60).trim() : t;
        List<GeneratedExamQuestion> list = new ArrayList<>();
        list.add(buildFallbackQuestion(
                "Which statement best describes a core idea of " + shortTopic + "?",
                "A central concept of " + shortTopic,
                List.of("A central concept of " + shortTopic,
                        "An unrelated historical event",
                        "A random vocabulary word",
                        "An opposite claim"),
                "The correct option is the only one that directly relates to " + shortTopic + "."));
        list.add(buildFallbackQuestion(
                "What is the best first step when reviewing " + shortTopic + "?",
                "Recall the key definitions",
                List.of("Recall the key definitions",
                        "Skip all examples",
                        "Ignore the main terms",
                        "Memorize unrelated facts"),
                "Starting with key definitions builds the foundation for " + shortTopic + "."));
        return list;
    }

    /** Fallback builder that shuffles options so the answer isn't always first. */
    private static GeneratedExamQuestion buildFallbackQuestion(String question, String correct, List<String> options, String explanation) {
        List<String> shuffled = new ArrayList<>(options);
        Collections.shuffle(shuffled);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < shuffled.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append("\"").append(shuffled.get(i).replace("\"", "'")).append("\"");
        }
        sb.append("]");
        GeneratedExamQuestion q = new GeneratedExamQuestion();
        q.question = question;
        q.optionsJson = sb.toString();
        q.correctAnswer = correct.replace("\"", "'");
        q.explanation = explanation;
        return q;
    }

    @Transactional
    public ExamAttempt submitAttempt(@NonNull UUID userId, @NonNull UUID examId, @NonNull SubmitExamAttemptRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));
        ExamClone exam = getExam(examId);

        List<ExamQuestion> questions = getExamQuestions(examId);
        Map<String, String> answers = req.answersAsMap();
        if (req.getAnswers()!=null && req.getAnswers().isArray()) {
            questions = questions.stream().filter(q->answers.containsKey(q.getId().toString())).toList();
        }
        if (questions.isEmpty()) throw new IllegalArgumentException("Select at least one exam question");
        int correct = 0;
        for (ExamQuestion q : questions) {
            String userAns = answers.get(q.getId().toString());
            if (userAns != null && q.getCorrectAnswer() != null
                    && userAns.trim().equalsIgnoreCase(q.getCorrectAnswer().trim())) {
                correct++;
            }
        }

        double percentage = ((double) correct / questions.size()) * 100.0;

        String answersJson = "{}";
        try {
            answersJson = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(answers);
        } catch (Exception ex) {
            log.warn("Could not serialize exam answers: {}", ex.toString());
        }

        notifications.result(user,"Exam completed",percentage);
        user.studied(percentage == 100 ? 100 : 50);
        ExamAttempt attempt = ExamAttempt.builder()
                .examClone(exam)
                .user(user)
                .scoreObtained(correct)
                .totalPossibleScore(questions.size())
                .percentageScore(percentage)
                .timeTakenSeconds(Math.clamp(Objects.requireNonNullElse(req.getTimeSpent(),0),0,86400))
                .userAnswersJson(answersJson)
                .completedAt(LocalDateTime.now())
                .build();

        return Objects.requireNonNull(examAttemptRepository.save(attempt));
    }

    @Transactional(readOnly = true)
    public List<ExamAttempt> getExamAttempts(@NonNull UUID examId) {
        getExam(examId);
        return examAttemptRepository.findByExamClone_IdOrderByStartedAtDesc(examId);
    }

    /** Analytics shaped for the frontend analytics tab (never null collections). */
    @Transactional(readOnly = true)
    public Map<String, Object> getExamAnalytics(@NonNull UUID examId) {
        ExamClone exam = getExam(examId);
        List<ExamQuestion> questions = getExamQuestions(examId);
        List<ExamAttempt> attempts = examAttemptRepository.findByExamClone_IdOrderByStartedAtDesc(examId);

        double average = 0.0;
        double best = 0.0;
        int totalTime = 0;
        List<Map<String, Object>> recent = new ArrayList<>();
        for (ExamAttempt a : attempts) {
            double score = a.getPercentageScore() != null ? a.getPercentageScore() : 0.0;
            average += score;
            if (score > best) best = score;
            if (a.getTimeTakenSeconds() != null) totalTime += a.getTimeTakenSeconds();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", a.getId() != null ? a.getId().toString() : null);
            row.put("score", Math.round(score * 10.0) / 10.0);
            row.put("createdAt", a.getStartedAt() != null ? a.getStartedAt().toString() : null);
            recent.add(row);
        }
        if (!attempts.isEmpty()) {
            average = average / attempts.size();
        }
        double trend = 0.0;
        if (recent.size() >= 2) {
            double latest = ((Number) recent.get(0).get("score")).doubleValue();
            double first = ((Number) recent.get(recent.size() - 1).get("score")).doubleValue();
            trend = Math.round((latest - first) * 10.0) / 10.0;
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("title", exam.getTitle());
        res.put("totalQuestions", questions.size());
        res.put("totalPossibleScore", questions.size());
        res.put("totalAttempts", attempts.size());
        res.put("attempts", attempts.size());
        res.put("averageScore", Math.round(average * 10.0) / 10.0);
        res.put("bestScore", Math.round(best * 10.0) / 10.0);
        res.put("totalTimeSpent", totalTime);
        res.put("recentAttempts", recent.size() > 10 ? recent.subList(0, 10) : recent);
        res.put("topicPerformance", List.of());
        res.put("difficultyPerformance", List.of());
        res.put("improvementTrend", trend);
        return res;
    }

    /**
     * Review queue: the user's most recent questions across their exams so the
     * Review page is functional instead of permanently empty.
     */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getReviewQueue(@NonNull UUID userId, int limit) {
        List<ExamClone> exams = examCloneRepository.findByUser_IdOrderByCreatedAtDesc(userId);
        List<Map<String, Object>> out = new ArrayList<>();
        int n = Math.min(Math.max(limit, 1), 50);
        for (ExamClone exam : exams) {
            List<ExamQuestion> qs = examQuestionRepository.findByExamClone_IdOrderByQuestionNumberAsc(exam.getId());
            for (ExamQuestion q : qs) {
                if (q.nextReviewAt != null && q.nextReviewAt.isAfter(LocalDateTime.now())) continue;
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", q.getId() != null ? q.getId().toString() : null);
                row.put("question", q.getQuestionText());
                row.put("correctAnswer", q.getCorrectAnswer());
                row.put("options", q.getOptions());
                row.put("difficulty", exam.getDifficultyLevel() != null ? exam.getDifficultyLevel() : "medium");
                row.put("topic", exam.getTargetExam() != null ? exam.getTargetExam() : "General");
                row.put("examCloneId", exam.getId() != null ? exam.getId().toString() : null);
                row.put("examCloneName", exam.getTitle());
                row.put("nextReviewAt", LocalDateTime.now().toString());
                row.put("repetitions", Objects.requireNonNullElse(q.repetitions,0));
                row.put("easeFactor", 2.5);
                out.add(row);
                if (out.size() >= n) {
                    return out;
                }
            }
        }
        return out;
    }

    @Transactional
    public void deleteExam(@NonNull UUID id) {
        getExam(id);
        ExamClone exam = getExam(id);
        bookmarks.deleteByQuestion_ExamClone_Id(id);
        examAttemptRepository.deleteAll(examAttemptRepository.findByExamClone_IdOrderByStartedAtDesc(id));
        examQuestionRepository.deleteAll(examQuestionRepository.findByExamClone_IdOrderByQuestionNumberAsc(id));
        examCloneRepository.delete(exam);
    }

    /** Record an upload against the exam, extract its text, and generate questions FROM that text. */
    @Transactional
    public ExamClone attachUpload(@NonNull UUID id, MultipartFile file) {
        ExamClone exam = getExam(id);
        String fileName = file != null && file.getOriginalFilename() != null
                ? file.getOriginalFilename()
                : "uploaded file";
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file is empty");
        }

        String extracted = extractText(file);
        if (extracted == null || extracted.isBlank()) {
            throw new IllegalArgumentException("Could not read any text from " + fileName
                    + ". The PDF may be scanned images — paste the text instead.");
        }
        String material = OpenRouterAiService.truncate(extracted.trim(), 12000);
        // Keep the list API light: short excerpt in description, full text for generation.
        exam.setFullExamStructureJson(material);
        exam.setDescription("Uploaded exam file: " + fileName + "\n\n"
                + OpenRouterAiService.truncate(extracted.trim(), 800));
        examCloneRepository.save(exam);

        // Remove any placeholder questions from creation so the quiz matches the PDF.
        examQuestionRepository.deleteAll(examQuestionRepository.findByExamClone_IdOrderByQuestionNumberAsc(id));
        int count = exam.getTotalQuestions() != null
                ? Math.min(Math.max(exam.getTotalQuestions(), 1), 20)
                : 10;
        List<GeneratedExamQuestion> generated = generateQuestionsWithAi(
                exam.getTargetExam() != null ? exam.getTargetExam() : "General",
                material, exam.getDifficultyLevel(), count);
        int num = 1;
        for (GeneratedExamQuestion g : generated) {
            ExamQuestion q = ExamQuestion.builder()
                    .examClone(exam)
                    .questionNumber(num++)
                    .questionText(g.question)
                    .optionsJson(g.optionsJson)
                    .correctAnswer(g.correctAnswer)
                    .explanation(g.explanation)
                    .points(1)
                    .build();
            examQuestionRepository.save(q);
        }
        exam.setTotalQuestions(generated.size());
        return Objects.requireNonNull(examCloneRepository.save(exam));
    }

    /** Backwards-compatible variant used when only a filename is known (no re-generation). */
    @Transactional
    public ExamClone attachUpload(@NonNull UUID id, String fileName) {
        ExamClone exam = getExam(id);
        String note = fileName != null && !fileName.isBlank() ? "Uploaded: " + fileName : "Uploaded exam file";
        String current = exam.getDescription() != null ? exam.getDescription() : "";
        if (!current.contains(note)) {
            exam.setDescription((current.isBlank() ? "" : current + "\n") + note);
        }
        return Objects.requireNonNull(examCloneRepository.save(exam));
    }

    /**
     * Extracts readable text from an uploaded file. Supports PDF (via PDFBox),
     * plain text (.txt/.md/.csv) and falls back to raw bytes-as-text.
     */
    public static String extractText(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return "";
        }
        String name = file.getOriginalFilename() != null ? file.getOriginalFilename().toLowerCase() : "";
        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase() : "";
        try (InputStream in = file.getInputStream()) {
            if (name.endsWith(".pdf") || contentType.contains("pdf")) {
                byte[] bytes = in.readAllBytes();
                try (PDDocument doc = Loader.loadPDF(bytes)) {
                    PDFTextStripper stripper = new PDFTextStripper();
                    stripper.setSortByPosition(true);
                    String text = stripper.getText(doc);
                    return text != null ? text.replaceAll("[ \\t\\x0B\\f\\r]+", " ").replaceAll("(?m)^ +", "").trim() : "";
                } catch (IOException pdfEx) {
                    log.warn("PDFBox could not parse {}: {}", name, pdfEx.toString());
                    return "";
                }
            }
            byte[] bytes = in.readAllBytes();
            String raw = new String(bytes, StandardCharsets.UTF_8).replace("\uFEFF", "");
            // Reject binary garbage (e.g. Word .docx zips) instead of generating from noise.
            long printable = raw.chars().filter(c -> c >= 32 || c == '\n' || c == '\r' || c == '\t').count();
            if (!raw.isBlank() && printable < raw.length() * 0.7) {
                log.warn("Upload {} looks binary, refusing to treat bytes as text", name);
                return "";
            }
            return raw.trim();
        } catch (IOException ex) {
            log.warn("Could not read upload {}: {}", name, ex.toString());
            return "";
        }
    }

    /** Generate and persist additional questions for an existing exam. */
    @Transactional
    public List<ExamQuestion> generateMoreQuestions(@NonNull UUID id, int count, String difficulty) {
        return generateMoreQuestions(id, count, difficulty, null, List.of());
    }

    @Transactional
    public List<ExamQuestion> generateMoreQuestions(@NonNull UUID id, int count, String difficulty, String topic) {
        return generateMoreQuestions(id, count, difficulty, topic, List.of());
    }

    @Transactional
    public List<ExamQuestion> generateMoreQuestions(@NonNull UUID id, int count, String difficulty, String topic, List<String> focusTopics) {
        ExamClone exam = getExam(id);
        int n = Math.min(Math.max(count, 1), 20);
        String effectiveTopic = topic != null && !topic.isBlank() ? topic
                : (exam.getTargetExam() != null && !exam.getTargetExam().isBlank() ? exam.getTargetExam() : "General");
        List<GeneratedExamQuestion> generated = generateQuestionsWithAi(
                effectiveTopic,
                generationSource(exam, effectiveTopic),
                difficulty, n, focusTopics != null ? focusTopics : List.of());
        List<ExamQuestion> existing = getExamQuestions(id);
        int start = existing.size() + 1;
        List<ExamQuestion> out = new ArrayList<>();
        int num = start;
        for (GeneratedExamQuestion g : generated) {
            ExamQuestion q = ExamQuestion.builder()
                    .examClone(exam)
                    .questionNumber(num++)
                    .questionText(g.question)
                    .optionsJson(g.optionsJson)
                    .correctAnswer(g.correctAnswer)
                    .explanation(g.explanation)
                    .points(1)
                    .build();
            out.add(Objects.requireNonNull(examQuestionRepository.save(q)));
        }
        exam.setTotalQuestions(existing.size()+out.size());
        return out;
    }

    /** Explain one stored question, AI-assisted with a deterministic fallback. */
    @Transactional(readOnly = true)
    public String explainQuestion(@NonNull UUID questionId, String userAnswer) {
        ExamQuestion q = examQuestionRepository.findById(questionId)
                .orElseThrow(() -> new IllegalArgumentException("Exam question not found with ID: " + questionId));
        ResourceAccess.requireOwner(q.getExamClone().getUser().getId());
        String explanation = openRouterAiService.chat(
                "You are a friendly, encouraging tutor. Explain exam answers in exactly 2 short sentences, "
                        + "plain text only (no markdown, no bold, no lists, no headings). "
                        + "First sentence: why the correct answer is right. Second sentence: one memorable tip.",
                "Question: " + q.getQuestionText()
                        + "\nOptions: " + (q.getOptionsJson() != null ? q.getOptionsJson() : "[]")
                        + "\nCorrect answer: " + q.getCorrectAnswer()
                        + (userAnswer != null && !userAnswer.isBlank() ? "\nStudent answered: " + userAnswer : "")
                        + "\nExplain why the correct answer is right.",
                0.6, 600);
        if (explanation != null && !explanation.isBlank()) {
            String cleaned = cleanExplanation(explanation);
            if (!cleaned.isBlank()) {
                return cleaned;
            }
        }
        if (q.getExplanation() != null && !q.getExplanation().isBlank()) {
            return q.getExplanation();
        }
        return "The correct answer is " + q.getCorrectAnswer() + ".";
    }
}
