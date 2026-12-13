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
    @org.springframework.beans.factory.annotation.Autowired private NotificationService notifications;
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

        List<String> types = req.getQuestionTypes();
        int i = 0;
        var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        for (GeneratedQuizQuestion g : generated) {
            String type = types == null || types.isEmpty() ? "multiple_choice" : types.get(i++ % types.size());
            JsonNode choices = openRouterAiService.parseJson(g.optionsJson);
            if ("true_false".equals(type)) {
                int choice = java.util.concurrent.ThreadLocalRandom.current().nextBoolean()
                        ? g.correctAnswerIndex : (g.correctAnswerIndex + 1) % choices.size();
                g.question += "\nProposed answer: " + choices.get(choice).asText();
                g.optionsJson = "[\"True\",\"False\"]";
                g.correctAnswerIndex = choice == g.correctAnswerIndex ? 0 : 1;
            } else if ("fill_blank".equals(type)) {
                g.question += "\nAnswer: ____";
                g.optionsJson = mapper.createArrayNode().add(choices.get(g.correctAnswerIndex)).toString();
                g.correctAnswerIndex = 0;
            }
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
            throw new IllegalStateException("Quiz generation unavailable. Try again shortly.");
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
                GeneratedQuizQuestion g = new GeneratedQuizQuestion();
                g.question = item.path("question").asText("Untitled question");
                g.optionsJson = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(opts);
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
        if (out.isEmpty()) throw new IllegalStateException("No valid questions generated");
        return out;
    }

    @Transactional
    public QuizAttempt submitAttempt(@NonNull UUID userId, @NonNull UUID quizId, @NonNull SubmitQuizAttemptRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));
        Quiz quiz = getQuiz(quizId);

        List<QuizQuestion> questions = getQuizQuestions(quizId);
        if (questions.isEmpty() || req.getAnswers()==null || (!req.getAnswers().isObject() && !req.getAnswers().isArray())) {
            throw new IllegalArgumentException("Questions and answers are required");
        }
        Map<String, String> answers = req.answersAsMap();
        int correct = 0;
        for (QuizQuestion q : questions) {
            String userAns = answers.get(q.getId().toString());
            if (req.getAnswers().isObject() && req.getAnswers().path(q.getId().toString()).isIntegralNumber()) {
                int index = req.getAnswers().path(q.getId().toString()).asInt();
                userAns = index >= 0 && index < q.getOptions().size() ? q.getOptions().get(index) : "";
                answers.put(q.getId().toString(), userAns);
            }
            if (userAns != null && isCorrectAnswer(q, userAns)) {
                correct++;
            }
        }

        double score = ((double) correct / questions.size()) * 100.0;

        notifications.result(user,"Quiz completed",score);
        user.studied(score == 100 ? 100 : 50);
        QuizAttempt attempt = QuizAttempt.builder()
                .quiz(quiz)
                .user(user)
                .scorePercentage(score)
                .startedAt(LocalDateTime.now().minusSeconds(Math.clamp(Objects.requireNonNullElse(req.getTimeSpent(), 0), 0, 86400)))
                .completedAt(LocalDateTime.now())
                .userAnswersJson(new com.fasterxml.jackson.databind.ObjectMapper().valueToTree(answers).toString())
                .build();
        attempt.setTotalQuestions(questions.size());
        attempt.setTimeSpent(Math.clamp(Objects.requireNonNullElse(req.getTimeSpent(), 0), 0, 86400));

        return Objects.requireNonNull(quizAttemptRepository.save(attempt));
    }

    private boolean isCorrectAnswer(QuizQuestion q, String userAns) {
        if (q.getCorrectAnswer() == null) {
            return false;
        }
        String trimmed = userAns == null ? "" : userAns.trim();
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
