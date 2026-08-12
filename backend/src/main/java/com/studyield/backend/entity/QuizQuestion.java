package com.studyield.backend.entity;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "quiz_questions")
public class QuizQuestion {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quiz_id", nullable = false)
    private Quiz quiz;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String questionText;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String optionsJson;

    private Integer correctAnswer;

    @Column(columnDefinition = "TEXT")
    private String explanation;

    public QuizQuestion() {}

    public QuizQuestion(UUID id, Quiz quiz, String questionText, String optionsJson, Integer correctAnswer, String explanation) {
        this.id = id;
        this.quiz = quiz;
        this.questionText = questionText;
        this.optionsJson = optionsJson;
        this.correctAnswer = correctAnswer;
        this.explanation = explanation;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public Quiz getQuiz() { return quiz; }
    public void setQuiz(Quiz quiz) { this.quiz = quiz; }
    public String getQuestionText() { return questionText; }
    public void setQuestionText(String questionText) { this.questionText = questionText; }
    public String getOptionsJson() { return optionsJson; }
    public void setOptionsJson(String optionsJson) { this.optionsJson = optionsJson; }
    public Integer getCorrectAnswer() { return correctAnswer; }
    public void setCorrectAnswer(Integer correctAnswer) { this.correctAnswer = correctAnswer; }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private UUID id;
        private Quiz quiz;
        private String questionText;
        private String optionsJson;
        private Integer correctAnswer;
        private String explanation;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder quiz(Quiz quiz) { this.quiz = quiz; return this; }
        public Builder questionText(String questionText) { this.questionText = questionText; return this; }
        public Builder optionsJson(String optionsJson) { this.optionsJson = optionsJson; return this; }
        public Builder correctAnswer(Integer correctAnswer) { this.correctAnswer = correctAnswer; return this; }
        public Builder explanation(String explanation) { this.explanation = explanation; return this; }

        public QuizQuestion build() {
            return new QuizQuestion(id, quiz, questionText, optionsJson, correctAnswer, explanation);
        }
    }
}
