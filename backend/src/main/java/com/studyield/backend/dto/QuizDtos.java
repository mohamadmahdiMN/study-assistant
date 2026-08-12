package com.studyield.backend.dto;

import java.util.Map;
import java.util.UUID;

public class QuizDtos {

    public static class CreateQuizRequest {
        private UUID studySetId;
        private String title;
        private String description;
        private Integer timeLimit;
        private Boolean isPublic;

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
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public Integer getTimeLimit() { return timeLimit; }
        public void setTimeLimit(Integer timeLimit) { this.timeLimit = timeLimit; }
        public Boolean getIsPublic() { return isPublic; }
        public void setIsPublic(Boolean isPublic) { this.isPublic = isPublic; }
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

    public static class SubmitQuizAttemptRequest {
        private Integer timeSpent;
        private Map<String, String> answers;

        public SubmitQuizAttemptRequest() {}
        public SubmitQuizAttemptRequest(Integer timeSpent, Map<String, String> answers) {
            this.timeSpent = timeSpent;
            this.answers = answers;
        }

        public Integer getTimeSpent() { return timeSpent; }
        public void setTimeSpent(Integer timeSpent) { this.timeSpent = timeSpent; }
        public Map<String, String> getAnswers() { return answers; }
        public void setAnswers(Map<String, String> answers) { this.answers = answers; }
    }
}
