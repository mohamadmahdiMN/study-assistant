package com.studyield.backend.service;

import com.studyield.backend.dto.QuizDtos.CreateQuizRequest;
import com.studyield.backend.dto.QuizDtos.SubmitQuizAttemptRequest;
import com.studyield.backend.entity.Quiz;
import com.studyield.backend.entity.QuizAttempt;
import com.studyield.backend.entity.QuizQuestion;
import com.studyield.backend.entity.User;
import com.studyield.backend.repository.QuizAttemptRepository;
import com.studyield.backend.repository.QuizQuestionRepository;
import com.studyield.backend.repository.QuizRepository;
import com.studyield.backend.repository.UserRepository;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@SuppressWarnings("null")
public class QuizService {

    private final QuizRepository quizRepository;
    private final QuizQuestionRepository quizQuestionRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final UserRepository userRepository;

    public QuizService(QuizRepository quizRepository, QuizQuestionRepository quizQuestionRepository, QuizAttemptRepository quizAttemptRepository, UserRepository userRepository) {
        this.quizRepository = quizRepository;
        this.quizQuestionRepository = quizQuestionRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<Quiz> getUserQuizzes(@NonNull UUID userId) {
        return quizRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public Quiz getQuiz(@NonNull UUID id) {
        return quizRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Quiz not found with ID: " + id));
    }

    @Transactional(readOnly = true)
    public List<QuizQuestion> getQuizQuestions(@NonNull UUID quizId) {
        return quizQuestionRepository.findByQuizId(quizId);
    }

    @Transactional
    public Quiz createQuiz(@NonNull UUID userId, @NonNull CreateQuizRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));

        Quiz quiz = Quiz.builder()
                .user(user)
                .title(req.getTitle())
                .description(req.getDescription())
                .timeLimitMinutes(req.getTimeLimit() != null ? req.getTimeLimit() : 15)
                .isAiGenerated(false)
                .build();

        Quiz savedQuiz = Objects.requireNonNull(quizRepository.save(quiz));

        createSampleQuestion(savedQuiz, "What is the primary role of Spring Boot in a full-stack application?",
                "[\"Serve REST APIs & Business Logic\", \"Render Browser UI\", \"Store File Assets\", \"DNS Resolution\"]",
                0, "Spring Boot runs backend business logic and REST controllers.");

        createSampleQuestion(savedQuiz, "Which annotation marks a Java class as a REST Controller in Spring Boot?",
                "[\"@RestController\", \"@Service\", \"@Repository\", \"@Component\"]",
                0, "@RestController handles incoming HTTP requests and returns JSON responses.");

        return savedQuiz;
    }

    private void createSampleQuestion(@NonNull Quiz quiz, String q, String opts, Integer ansIndex, String exp) {
        QuizQuestion question = QuizQuestion.builder()
                .quiz(quiz)
                .questionText(q)
                .optionsJson(opts)
                .correctAnswer(ansIndex)
                .explanation(exp)
                .build();
        quizQuestionRepository.save(question);
    }

    @Transactional
    public QuizAttempt submitAttempt(@NonNull UUID userId, @NonNull UUID quizId, @NonNull SubmitQuizAttemptRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));
        Quiz quiz = getQuiz(quizId);

        List<QuizQuestion> questions = getQuizQuestions(quizId);
        int correct = 0;
        if (req.getAnswers() != null) {
            for (QuizQuestion q : questions) {
                String userAnsStr = req.getAnswers().get(q.getId().toString());
                if (userAnsStr != null && q.getCorrectAnswer() != null) {
                    try {
                        int userAns = Integer.parseInt(userAnsStr.trim());
                        if (userAns == q.getCorrectAnswer()) {
                            correct++;
                        }
                    } catch (NumberFormatException ignored) {
                        // Handled safely
                    }
                }
            }
        }

        double score = questions.isEmpty() ? 100.0 : ((double) correct / questions.size()) * 100.0;

        QuizAttempt attempt = QuizAttempt.builder()
                .quiz(quiz)
                .user(user)
                .scorePercentage(score)
                .startedAt(LocalDateTime.now().minusMinutes(5))
                .completedAt(LocalDateTime.now())
                .userAnswersJson("{}")
                .build();

        return Objects.requireNonNull(quizAttemptRepository.save(attempt));
    }
}
