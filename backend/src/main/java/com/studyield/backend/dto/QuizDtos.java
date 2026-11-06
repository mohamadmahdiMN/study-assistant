package com.studyield.backend.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class QuizDtos {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CreateQuizRequest {
        private UUID studySetId;
        private String title;
        private String topic;
        private String description;
        private Integer timeLimit;
        private Integer timeLimitMinutes;
        private Boolean isPublic;
        private Integer questionCount;
        private Integer count;
        private List<String> questionTypes;
        private String difficulty;

        public CreateQuizRequest() {}
        public CreateQuizRequest(UUID studySetId, String title, String description, Integer timeLimit, Boolean isPublic) {
            this.studySetId = studySetId;
            this.title = title;
            this.description = description;
            this.timeLimit = timeLimit;
            this.isPublic = isPublic;
        }

        public UUID getStudySetId() { return studySetId; }
        public void setStudySetId(UUID studySetId) { this.studySetId = studySetId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getTopic() { return topic; }
        public void setTopic(String topic) { this.topic = topic; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public Integer getTimeLimit() { return timeLimit != null ? timeLimit : timeLimitMinutes; }
        public void setTimeLimit(Integer timeLimit) { this.timeLimit = timeLimit; }
        public Integer getTimeLimitMinutes() { return timeLimitMinutes; }
        public void setTimeLimitMinutes(Integer timeLimitMinutes) { this.timeLimitMinutes = timeLimitMinutes; }
        public Boolean getIsPublic() { return isPublic; }
        public void setIsPublic(Boolean isPublic) { this.isPublic = isPublic; }
        public Integer getQuestionCount() {
            if (questionCount != null) return questionCount;
            return count;
        }
        public void setQuestionCount(Integer questionCount) { this.questionCount = questionCount; }
        public Integer getCount() { return count; }
        public void setCount(Integer count) { this.count = count; }
        public List<String> getQuestionTypes() { return questionTypes; }
        public void setQuestionTypes(List<String> questionTypes) { this.questionTypes = questionTypes; }
        public String getDifficulty() { return difficulty; }
        public void setDifficulty(String difficulty) { this.difficulty = difficulty; }

        /** Effective topic/title used for AI generation prompts. */
        public String effectiveTopic() {
            if (topic != null && !topic.isBlank()) return topic;
            if (title != null && !title.isBlank()) return title;
            return "General Knowledge";
        }
    }

    public static class GenerateQuizRequest {
        private UUID studySetId;
        private String topic;
        private Integer questionCount;
        private String difficulty;

        public GenerateQuizRequest() {}
        public GenerateQuizRequest(UUID studySetId, String topic, Integer questionCount, String difficulty) {
            this.studySetId = studySetId;
            this.topic = topic;
            this.questionCount = questionCount;
            this.difficulty = difficulty;
        }

        public UUID getStudySetId() { return studySetId; }
        public void setStudySetId(UUID studySetId) { this.studySetId = studySetId; }
        public String getTopic() { return topic; }
        public void setTopic(String topic) { this.topic = topic; }
        public Integer getQuestionCount() { return questionCount; }
        public void setQuestionCount(Integer questionCount) { this.questionCount = questionCount; }
        public String getDifficulty() { return difficulty; }
        public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SubmitQuizAttemptRequest {
        private Integer timeSpent;
        private Integer totalTimeSpent;
        private JsonNode answers;

        public SubmitQuizAttemptRequest() {}
        public SubmitQuizAttemptRequest(Integer timeSpent, JsonNode answers) {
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
         * Normalizes both supported answer shapes into questionId -&gt; answer:
         * object form {"qid": "0"} and list form [{"questionId": "...", "answer": "..."}].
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
                    if (ans.isMissingNode() || ans.isNull()) {
                        ans = item.path("selectedOption");
                    }
                    if (!qid.isMissingNode() && !qid.isNull() && ans != null && !ans.isMissingNode() && !ans.isNull()) {
                        map.put(qid.asText(), ans.asText());
                    }
                }
            }
            return map;
        }
    }

    /** Single generated/persisted question payload used with AI generation. */
    public static class GeneratedQuestion {
        private String question;
        private List<String> options = new ArrayList<>();
        private Integer correctAnswerIndex;
        private String explanation;

        public String getQuestion() { return question; }
        public void setQuestion(String question) { this.question = question; }
        public List<String> getOptions() { return options; }
        public void setOptions(List<String> options) { this.options = options; }
        public Integer getCorrectAnswerIndex() { return correctAnswerIndex; }
        public void setCorrectAnswerIndex(Integer correctAnswerIndex) { this.correctAnswerIndex = correctAnswerIndex; }
        public String getExplanation() { return explanation; }
        public void setExplanation(String explanation) { this.explanation = explanation; }
    }
}
