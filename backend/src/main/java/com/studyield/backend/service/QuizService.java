package com.studyield.backend.service;

import com.studyield.backend.security.ResourceAccess;

import com.fasterxml.jackson.databind.JsonNode;
import com.studyield.backend.dto.QuizDtos.CreateQuizRequest;
import com.studyield.backend.dto.QuizDtos.SubmitQuizAttemptRequest;
import com.studyield.backend.entity.Quiz;
import com.studyield.backend.entity.QuizAttempt;
import com.studyield.backend.entity.QuizQuestion;
import com.studyield.backend.entity.StudySet;
import com.studyield.backend.entity.User;
import com.studyield.backend.repository.QuizAttemptRepository;
import com.studyield.backend.repository.QuizQuestionRepository;
import com.studyield.backend.repository.QuizRepository;
import com.studyield.backend.repository.StudySetRepository;
import com.studyield.backend.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
@SuppressWarnings("null")
public class QuizService {

    private static final Logger log = LoggerFactory.getLogger(QuizService.class);

    private final QuizRepository quizRepository;
    private final QuizQuestionRepository quizQuestionRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final UserRepository userRepository;
    private final StudySetRepository studySetRepository;
    private final OpenRouterAiService openRouterAiService;

    public QuizService(QuizRepository quizRepository, QuizQuestionRepository quizQuestionRepository, QuizAttemptRepository quizAttemptRepository, UserRepository userRepository, StudySetRepository studySetRepository, OpenRouterAiService openRouterAiService) {
        this.quizRepository = quizRepository;
        this.quizQuestionRepository = quizQuestionRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.userRepository = userRepository;
        this.studySetRepository = studySetRepository;
        this.openRouterAiService = openRouterAiService;
    }

    @Transactional(readOnly = true)
    public List<Quiz> getUserQuizzes(@NonNull UUID userId) {
        return quizRepository.findByUser_IdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public Quiz getQuiz(@NonNull UUID id) {
        Quiz resource = quizRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Quiz not found with ID: " + id));
        ResourceAccess.requireOwner(resource.getUser().getId());
        return resource;
    }

    @Transactional(readOnly = true)
    public List<QuizQuestion> getQuizQuestions(@NonNull UUID quizId) {
        getQuiz(quizId);
        return quizQuestionRepository.findByQuiz_Id(quizId);
    }

    @Transactional(readOnly = true)
    public List<Quiz> getStudySetQuizzes(UUID studySetId) {
        StudySet set = studySetRepository.findById(studySetId).orElseThrow(() -> new IllegalArgumentException("Study set not found"));
        ResourceAccess.requireOwner(set.getUser().getId());
        return quizRepository.findByStudySet_Id(studySetId);
    }

    @Transactional(readOnly = true)
    public QuizAttempt getAttempt(UUID id) {
        QuizAttempt attempt = quizAttemptRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Quiz attempt not found"));
        ResourceAccess.requireOwner(attempt.getUser().getId());
        attempt.setTotalQuestions(quizQuestionRepository.findByQuiz_Id(attempt.getQuiz().getId()).size());
        return attempt;
    }

    @Transactional(readOnly = true)
    public List<QuizAttempt> getAttempts(UUID quizId) {
        getQuiz(quizId);
        int count = quizQuestionRepository.findByQuiz_Id(quizId).size();
        List<QuizAttempt> attempts = quizAttemptRepository.findByQuiz_IdOrderByStartedAtDesc(quizId);
        attempts.forEach(attempt -> attempt.setTotalQuestions(count));
        return attempts;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getAttemptDetail(UUID id) {
        QuizAttempt attempt = getAttempt(id);
        JsonNode saved = openRouterAiService.parseJson(attempt.getUserAnswersJson());
        List<Map<String, Object>> answers = new ArrayList<>();
        for (QuizQuestion question : getQuizQuestions(attempt.getQuiz().getId())) {
            String answer = saved == null ? "" : saved.path(question.getId().toString()).asText("");
            answers.add(Map.of("id", question.getId(), "attemptId", id, "questionId", question.getId(),
                    "userAnswer", answer, "isCorrect", isCorrectAnswer(question, answer), "timeSpent", 0));
        }
        return Map.of("attempt", attempt, "answers", answers);
    }

    @Transactional
    public Quiz createQuiz(@NonNull UUID userId, @NonNull CreateQuizRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));

        StudySet studySet = null;
        if (req.getStudySetId() != null) {
            studySet = studySetRepository.findById(req.getStudySetId()).orElseThrow(() -> new IllegalArgumentException("Study set not found"));
            ResourceAccess.requireOwner(studySet.getUser().getId());
        }

        String title = (req.getTitle() != null && !req.getTitle().isBlank())
                ? req.getTitle()
                : "AI Generated Quiz: " + req.effectiveTopic();

        Quiz quiz = Quiz.builder()
                .user(user)
                .studySet(studySet)
                .title(title)
                .description(req.getDescription())
                .timeLimitMinutes(req.getTimeLimit() != null ? req.getTimeLimit() : 15)
                .isAiGenerated(true)
                .build();

        Quiz savedQuiz = Objects.requireNonNull(quizRepository.save(quiz));

        int count = req.getQuestionCount() != null ? Math.min(Math.max(req.getQuestionCount(), 1), 20) : 5;
        String context = req.effectiveTopic();
        if (studySet != null) {
            context = studySet.getTitle() + "\n" + Objects.toString(studySet.getDescription(), "") + "\n"
                    + studySet.getFlashcards().stream().map(card -> card.getFront() + "\n" + card.getBack())
                    .collect(java.util.stream.Collectors.joining("\n"));
        }
        List<GeneratedQuizQuestion> generated = generateQuestionsWithAi(OpenRouterAiService.truncate(context, 6000), req.getDifficulty(), count);

        for (GeneratedQuizQuestion g : generated) {
            createQuestion(savedQuiz, g.question, g.optionsJson, g.correctAnswerIndex, g.explanation);
        }
        savedQuiz.setQuestionCount(generated.size());

        return savedQuiz;
    }

    private void createQuestion(@NonNull Quiz quiz, String q, String opts, Integer ansIndex, String exp) {
        QuizQuestion question = QuizQuestion.builder()
                .quiz(quiz)
                .questionText(q)
                .optionsJson(opts)
                .correctAnswer(ansIndex)
                .explanation(exp)
                .build();
        quizQuestionRepository.save(question);
    }

    private static class GeneratedQuizQuestion {
        String question;
        String optionsJson;
        int correctAnswerIndex;
        String explanation;
    }

    private List<GeneratedQuizQuestion> generateQuestionsWithAi(String topic, String difficulty, int count) {
        List<GeneratedQuizQuestion> fallback = sampleQuestions();
        while (fallback.size() > count) {
            fallback.remove(fallback.size() - 1);
        }

        String json = openRouterAiService.chatJson(
                "You are an expert teacher that writes multiple-choice quiz questions. "
                        + "Vary the position of the correct option randomly across questions — it must NOT always be the first option.",
                "Generate " + count + " multiple-choice quiz questions about: " + topic
                        + (difficulty != null && !difficulty.isBlank() ? " (difficulty: " + difficulty + ")" : "")
                        + ". Respond as a JSON array where each item has: "
                        + "\"question\" (string), \"options\" (array of exactly 4 strings), "
                        + "\"correctAnswerIndex\" (0-3), \"explanation\" (1-2 sentences).");
        JsonNode node = openRouterAiService.asArray(openRouterAiService.parseJson(json));
        if (node == null || !node.isArray() || node.isEmpty()) {
            if (openRouterAiService.isConfigured()) {
                log.warn("OpenRouter quiz generation failed, using sample questions");
            }
            return fallback;
        }

        List<GeneratedQuizQuestion> out = new ArrayList<>();
        for (JsonNode item : node) {
            try {
                JsonNode options = item.path("options");
                if (!options.isArray() || options.size() < 2) {
                    continue;
                }
                List<String> opts = new ArrayList<>();
                for (JsonNode o : options) {
                    opts.add(o.asText());
                }
                if (opts.size() < 2) {
                    continue;
                }
                while (opts.size() > 4) {
                    opts.remove(opts.size() - 1);
                }
                int aiIndex = item.path("correctAnswerIndex").isInt()
                        ? Math.max(0, Math.min(item.path("correctAnswerIndex").asInt(0), opts.size() - 1))
                        : 0;
                String correctOpt = opts.get(aiIndex);
                // Shuffle so the correct answer lands at a random position instead of
                // inheriting the model's first-option bias (which made "A" always right).
                Collections.shuffle(opts);
                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < opts.size(); i++) {
                    if (i > 0) sb.append(", ");
                    sb.append("\"").append(opts.get(i).replace("\"", "'")).append("\"");
                }
                sb.append("]");
                GeneratedQuizQuestion g = new GeneratedQuizQuestion();
                g.question = item.path("question").asText("Untitled question");
                g.optionsJson = sb.toString();
                g.correctAnswerIndex = Math.max(0, opts.indexOf(correctOpt));
                g.explanation = item.path("explanation").asText("");
                out.add(g);
            } catch (Exception ex) {
                log.warn("Skipping malformed AI question: {}", ex.toString());
            }
            if (out.size() >= count) {
                break;
            }
        }
        return out.isEmpty() ? fallback : out;
    }

    private List<GeneratedQuizQuestion> sampleQuestions() {
        List<GeneratedQuizQuestion> list = new ArrayList<>();
        GeneratedQuizQuestion q1 = new GeneratedQuizQuestion();
        q1.question = "What is the primary role of Spring Boot in a full-stack application?";
        q1.optionsJson = "[\"Render Browser UI\", \"Store File Assets\", \"Serve REST APIs & Business Logic\", \"DNS Resolution\"]";
        q1.correctAnswerIndex = 2;
        q1.explanation = "Spring Boot runs backend business logic and REST controllers.";
        list.add(q1);
        GeneratedQuizQuestion q2 = new GeneratedQuizQuestion();
        q2.question = "Which annotation marks a Java class as a REST Controller in Spring Boot?";
        q2.optionsJson = "[\"@Service\", \"@Repository\", \"@Component\", \"@RestController\"]";
        q2.correctAnswerIndex = 3;
        q2.explanation = "@RestController handles incoming HTTP requests and returns JSON responses.";
        list.add(q2);
        GeneratedQuizQuestion q3 = new GeneratedQuizQuestion();
        q3.question = "What does React use to update the UI efficiently?";
        q3.optionsJson = "[\"Full page reloads\", \"Virtual DOM diffing\", \"Direct SQL queries\", \"Manual DOM polling\"]";
        q3.correctAnswerIndex = 1;
        q3.explanation = "React compares a Virtual DOM tree to minimize real DOM updates.";
        list.add(q3);
        GeneratedQuizQuestion q4 = new GeneratedQuizQuestion();
        q4.question = "Which HTTP method is conventionally used to create a resource?";
        q4.optionsJson = "[\"GET\", \"DELETE\", \"POST\", \"HEAD\"]";
        q4.correctAnswerIndex = 2;
        q4.explanation = "POST submits data to create a new resource on the server.";
        list.add(q4);
        GeneratedQuizQuestion q5 = new GeneratedQuizQuestion();
        q5.question = "What does JWT stand for in authentication flows?";
        q5.optionsJson = "[\"Java Web Tool\", \"JSON Web Token\", \"Joint Wire Transfer\", \"Just Write Tests\"]";
        q5.correctAnswerIndex = 1;
        q5.explanation = "A JSON Web Token carries signed claims used for stateless auth.";
        list.add(q5);
        return list;
    }

    @Transactional
    public QuizAttempt submitAttempt(@NonNull UUID userId, @NonNull UUID quizId, @NonNull SubmitQuizAttemptRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));
        Quiz quiz = getQuiz(quizId);

        List<QuizQuestion> questions = getQuizQuestions(quizId);
        Map<String, String> answers = req.answersAsMap();
        int correct = 0;
        for (QuizQuestion q : questions) {
            String userAns = answers.get(q.getId().toString());
            if (userAns != null && isCorrectAnswer(q, userAns)) {
                correct++;
            }
        }

        double score = questions.isEmpty() ? 100.0 : ((double) correct / questions.size()) * 100.0;

        QuizAttempt attempt = QuizAttempt.builder()
                .quiz(quiz)
                .user(user)
                .scorePercentage(score)
                .startedAt(LocalDateTime.now().minusMinutes(5))
                .completedAt(LocalDateTime.now())
                .userAnswersJson(new com.fasterxml.jackson.databind.ObjectMapper().valueToTree(answers).toString())
                .build();
        attempt.setTotalQuestions(questions.size());
        attempt.setTimeSpent(req.getTimeSpent() != null ? req.getTimeSpent() : 0);

        return Objects.requireNonNull(quizAttemptRepository.save(attempt));
    }

    private boolean isCorrectAnswer(QuizQuestion q, String userAns) {
        if (q.getCorrectAnswer() == null) {
            return false;
        }
        String trimmed = userAns == null ? "" : userAns.trim();
        try {
            return Integer.parseInt(trimmed) == q.getCorrectAnswer();
        } catch (NumberFormatException ignored) {
            // Fall through to option-text comparison below.
        }
        try {
            JsonNode options = openRouterAiService.parseJson(q.getOptionsJson());
            if (options != null && options.isArray()) {
                int idx = q.getCorrectAnswer();
                if (idx >= 0 && idx < options.size()) {
                    return options.get(idx).asText().equalsIgnoreCase(trimmed);
                }
            }
        } catch (Exception ignored) {
            // Safely treated as incorrect.
        }
        return false;
    }
}
