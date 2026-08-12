package com.studyield.backend.dto;

import java.util.UUID;

public class TeachBackDtos {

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

    public static class SubmitTeachBackRequest {
        private String userExplanation;
        public SubmitTeachBackRequest() {}
        public SubmitTeachBackRequest(String userExplanation) { this.userExplanation = userExplanation; }
        public String getUserExplanation() { return userExplanation; }
        public void setUserExplanation(String userExplanation) { this.userExplanation = userExplanation; }
    }
}
