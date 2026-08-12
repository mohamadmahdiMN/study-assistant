package com.studyield.backend.service;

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
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@SuppressWarnings("null")
public class ExamCloneService {

    private final ExamCloneRepository examCloneRepository;
    private final ExamQuestionRepository examQuestionRepository;
    private final ExamAttemptRepository examAttemptRepository;
    private final UserRepository userRepository;

    public ExamCloneService(ExamCloneRepository examCloneRepository, ExamQuestionRepository examQuestionRepository, ExamAttemptRepository examAttemptRepository, UserRepository userRepository) {
        this.examCloneRepository = examCloneRepository;
        this.examQuestionRepository = examQuestionRepository;
        this.examAttemptRepository = examAttemptRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<ExamClone> getUserExams(@NonNull UUID userId) {
        return examCloneRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public ExamClone getExam(@NonNull UUID id) {
        return examCloneRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Exam not found with ID: " + id));
    }

    @Transactional(readOnly = true)
    public List<ExamQuestion> getExamQuestions(@NonNull UUID examId) {
        return examQuestionRepository.findByExamCloneIdOrderByQuestionNumberAsc(examId);
    }

    @Transactional
    public ExamClone createExamClone(@NonNull UUID userId, @NonNull CreateExamCloneRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));

        ExamClone exam = ExamClone.builder()
                .user(user)
                .title(req.getTitle())
                .targetExam(req.getSubject() != null ? req.getSubject() : "General")
                .description(req.getOriginalText())
                .difficultyLevel("medium")
                .totalQuestions(2)
                .timeLimitMinutes(60)
                .build();

        ExamClone savedExam = Objects.requireNonNull(examCloneRepository.save(exam));

        addExamQuestion(savedExam, 1, "Which JPA annotation is used to designate a primary key field?",
                "[\"@Id\", \"@Key\", \"@PrimaryKey\", \"@Column\"]", "@Id", "The @Id annotation specifies the primary key of an entity.");

        addExamQuestion(savedExam, 2, "How does React manage dynamic UI updates efficiently?",
                "[\"Virtual DOM Diffing\", \"Direct WebGL Calls\", \"Server HTML Refresh\", \"Cron Polling\"]",
                "Virtual DOM Diffing", "React uses a Virtual DOM tree comparison (diffing algorithm) to optimize updates.");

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

    @Transactional
    public ExamAttempt submitAttempt(@NonNull UUID userId, @NonNull UUID examId, @NonNull SubmitExamAttemptRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));
        ExamClone exam = getExam(examId);

        List<ExamQuestion> questions = getExamQuestions(examId);
        int correct = 0;
        if (req.getAnswers() != null) {
            for (ExamQuestion q : questions) {
                String userAns = req.getAnswers().get(q.getId().toString());
                if (userAns != null && userAns.trim().equalsIgnoreCase(q.getCorrectAnswer().trim())) {
                    correct++;
                }
            }
        }

        double percentage = questions.isEmpty() ? 100.0 : ((double) correct / questions.size()) * 100.0;

        ExamAttempt attempt = ExamAttempt.builder()
                .examClone(exam)
                .user(user)
                .scoreObtained(correct)
                .totalPossibleScore(questions.size())
                .percentageScore(percentage)
                .timeTakenSeconds(req.getTimeSpent() != null ? req.getTimeSpent() : 120)
                .userAnswersJson("{}")
                .build();

        return Objects.requireNonNull(examAttemptRepository.save(attempt));
    }
}
