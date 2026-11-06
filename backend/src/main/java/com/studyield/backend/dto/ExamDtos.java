package com.studyield.backend.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.LinkedHashMap;
import java.util.Map;
public class ExamDtos {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CreateExamCloneRequest {
        private String title;
        private String subject;
        private String originalText;
        private String examText;
        private String description;
        private String difficulty;
        private Integer questionCount;
        private Integer count;
        private Integer timeLimitMinutes;
        private Boolean deferGeneration;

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
        public String getExamText() { return examText; }
        public void setExamText(String examText) { this.examText = examText; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getDifficulty() { return difficulty; }
        public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
        public Integer getQuestionCount() {
            if (questionCount != null) return questionCount;
            return count;
        }
        public void setQuestionCount(Integer questionCount) { this.questionCount = questionCount; }
        public Integer getCount() { return count; }
        public void setCount(Integer count) { this.count = count; }
        public Integer getTimeLimitMinutes() { return timeLimitMinutes; }
        public void setTimeLimitMinutes(Integer timeLimitMinutes) { this.timeLimitMinutes = timeLimitMinutes; }
        public Boolean getDeferGeneration() { return deferGeneration != null && deferGeneration; }
        public void setDeferGeneration(Boolean deferGeneration) { this.deferGeneration = deferGeneration; }

        public String effectiveTopic() {
            if (subject != null && !subject.isBlank()) return subject;
            if (title != null && !title.isBlank()) return title;
            return "General";
        }

        public String effectiveSourceText() {
            if (examText != null && !examText.isBlank()) return examText;
            if (originalText != null && !originalText.isBlank()) return originalText;
            if (description != null && !description.isBlank()) return description;
            return effectiveTopic();
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SubmitExamAttemptRequest {
        private Integer timeSpent;
        private Integer totalTimeSpent;
        private JsonNode answers;

        public SubmitExamAttemptRequest() {}
        public SubmitExamAttemptRequest(Integer timeSpent, JsonNode answers) {
            this.timeSpent = timeSpent;
            this.answers = answers;
        }

        public Integer getTimeSpent() { return timeSpent != null ? timeSpent : totalTimeSpent; }
        public void setTimeSpent(Integer timeSpent) { this.timeSpent = timeSpent; }
        public Integer getTotalTimeSpent() { return totalTimeSpent; }
        public void setTotalTimeSpent(Integer totalTimeSpent) { this.totalTimeSpent = totalTimeSpent; }
        public JsonNode getAnswers() { return answers; }
        public void setAnswers(JsonNode answers) { this.answers = answers; }

        /**
         * Normalizes object-form and list-form answers into questionId -&gt; answer.
         */
        public Map<String, String> answersAsMap() {
            Map<String, String> map = new LinkedHashMap<>();
            if (answers == null || answers.isNull()) {
                return map;
            }
            if (answers.isObject()) {
                answers.fields().forEachRemaining(e -> {
                    if (e.getValue() != null && !e.getValue().isNull()) {
                        map.put(e.getKey(), e.getValue().asText());
                    }
                });
            } else if (answers.isArray()) {
                for (JsonNode item : answers) {
                    JsonNode qid = item.path("questionId");
                    if (qid.isMissingNode() || qid.isNull()) {
                        qid = item.path("question_id");
                    }
                    if (qid.isMissingNode() || qid.isNull()) {
                        qid = item.path("id");
                    }
                    JsonNode ans = item.path("answer");
                    if (!qid.isMissingNode() && !qid.isNull() && ans != null && !ans.isMissingNode() && !ans.isNull()) {
                        map.put(qid.asText(), ans.asText());
                    }
                }
            }
            return map;
        }
    }
}
