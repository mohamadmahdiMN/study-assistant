package com.studyield.backend.dto;

import java.util.Map;
public class ExamDtos {

    public static class CreateExamCloneRequest {
        private String title;
        private String subject;
        private String originalText;

        public CreateExamCloneRequest() {}
        public CreateExamCloneRequest(String title, String subject, String originalText) {
            this.title = title;
            this.subject = subject;
            this.originalText = originalText;
        }

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getSubject() { return subject; }
        public void setSubject(String subject) { this.subject = subject; }
        public String getOriginalText() { return originalText; }
        public void setOriginalText(String originalText) { this.originalText = originalText; }
    }

    public static class SubmitExamAttemptRequest {
        private Integer timeSpent;
        private Map<String, String> answers;

        public SubmitExamAttemptRequest() {}
        public SubmitExamAttemptRequest(Integer timeSpent, Map<String, String> answers) {
            this.timeSpent = timeSpent;
            this.answers = answers;
        }

        public Integer getTimeSpent() { return timeSpent; }
        public void setTimeSpent(Integer timeSpent) { this.timeSpent = timeSpent; }
        public Map<String, String> getAnswers() { return answers; }
        public void setAnswers(Map<String, String> answers) { this.answers = answers; }
    }
}
