package com.studyield.backend.entity;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "exam_questions")
public class ExamQuestion {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_clone_id", nullable = false)
    private ExamClone examClone;

    private Integer questionNumber = 1;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String questionText;

    @Column(columnDefinition = "TEXT")
    private String optionsJson;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String correctAnswer;

    @Column(columnDefinition = "TEXT")
    private String explanation;

    private Integer points = 1;

    public ExamQuestion() {}

    public ExamQuestion(UUID id, ExamClone examClone, Integer questionNumber, String questionText, String optionsJson, String correctAnswer, String explanation, Integer points) {
        this.id = id;
        this.examClone = examClone;
        this.questionNumber = questionNumber != null ? questionNumber : 1;
        this.questionText = questionText;
        this.optionsJson = optionsJson;
        this.correctAnswer = correctAnswer;
        this.explanation = explanation;
        this.points = points != null ? points : 1;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public ExamClone getExamClone() { return examClone; }
    public void setExamClone(ExamClone examClone) { this.examClone = examClone; }
    public Integer getQuestionNumber() { return questionNumber; }
    public void setQuestionNumber(Integer questionNumber) { this.questionNumber = questionNumber; }
    public String getQuestionText() { return questionText; }
    public void setQuestionText(String questionText) { this.questionText = questionText; }
    public String getOptionsJson() { return optionsJson; }
    public void setOptionsJson(String optionsJson) { this.optionsJson = optionsJson; }
    public String getCorrectAnswer() { return correctAnswer; }
    public void setCorrectAnswer(String correctAnswer) { this.correctAnswer = correctAnswer; }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
    public Integer getPoints() { return points; }
    public void setPoints(Integer points) { this.points = points; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private UUID id;
        private ExamClone examClone;
        private Integer questionNumber = 1;
        private String questionText;
        private String optionsJson;
        private String correctAnswer;
        private String explanation;
        private Integer points = 1;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder examClone(ExamClone examClone) { this.examClone = examClone; return this; }
        public Builder questionNumber(Integer questionNumber) { this.questionNumber = questionNumber; return this; }
        public Builder questionText(String questionText) { this.questionText = questionText; return this; }
        public Builder optionsJson(String optionsJson) { this.optionsJson = optionsJson; return this; }
        public Builder correctAnswer(String correctAnswer) { this.correctAnswer = correctAnswer; return this; }
        public Builder explanation(String explanation) { this.explanation = explanation; return this; }
        public Builder points(Integer points) { this.points = points; return this; }

        public ExamQuestion build() {
            return new ExamQuestion(id, examClone, questionNumber, questionText, optionsJson, correctAnswer, explanation, points);
        }
    }
}
