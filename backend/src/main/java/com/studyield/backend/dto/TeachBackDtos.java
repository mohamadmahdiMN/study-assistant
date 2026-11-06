package com.studyield.backend.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.UUID;

public class TeachBackDtos {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CreateTeachBackRequest {
        private String topic;
        private String referenceContent;
        private UUID studySetId;

        public CreateTeachBackRequest() {}
        public CreateTeachBackRequest(String topic, String referenceContent, UUID studySetId) {
            this.topic = topic;
            this.referenceContent = referenceContent;
            this.studySetId = studySetId;
        }

        public String getTopic() { return topic; }
        public void setTopic(String topic) { this.topic = topic; }
        public String getReferenceContent() { return referenceContent; }
        public void setReferenceContent(String referenceContent) { this.referenceContent = referenceContent; }
        public UUID getStudySetId() { return studySetId; }
        public void setStudySetId(UUID studySetId) { this.studySetId = studySetId; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SubmitTeachBackRequest {
        private String userExplanation;
        private String explanation;
        private String difficultyLevel;
        public SubmitTeachBackRequest() {}
        public SubmitTeachBackRequest(String userExplanation) { this.userExplanation = userExplanation; }
        public String getUserExplanation() {
            if (userExplanation != null && !userExplanation.isBlank()) return userExplanation;
            return explanation;
        }
        public void setUserExplanation(String userExplanation) { this.userExplanation = userExplanation; }
        public String getExplanation() { return explanation; }
        public void setExplanation(String explanation) { this.explanation = explanation; }
        public String getDifficultyLevel() { return difficultyLevel; }
        public void setDifficultyLevel(String difficultyLevel) { this.difficultyLevel = difficultyLevel; }
    }
}
