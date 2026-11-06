package com.studyield.backend.dto;

import java.util.UUID;

public class AiDtos {

    public static class GenerateFlashcardsRequest {
        private String topic;
        private String prompt;
        private Integer count;
        private UUID studySetId;
        private String text;
        private String content;

        public GenerateFlashcardsRequest() {}
        public GenerateFlashcardsRequest(String topic, String prompt, Integer count, UUID studySetId, String text) {
            this.topic = topic;
            this.prompt = prompt;
            this.count = count;
            this.studySetId = studySetId;
            this.text = text;
        }

        public String getTopic() { return topic; }
        public void setTopic(String topic) { this.topic = topic; }
        public String getPrompt() { return prompt; }
        public void setPrompt(String prompt) { this.prompt = prompt; }
        public Integer getCount() { return count; }
        public void setCount(Integer count) { this.count = count; }
        public UUID getStudySetId() { return studySetId; }
        public void setStudySetId(UUID studySetId) { this.studySetId = studySetId; }
        public String getText() { return text; }
        public void setText(String text) { this.text = text; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
    }

    public static class GenerateQuizRequest {
        private String topic;
        private Integer count;
        private UUID studySetId;

        public GenerateQuizRequest() {}
        public GenerateQuizRequest(String topic, Integer count, UUID studySetId) {
            this.topic = topic;
            this.count = count;
            this.studySetId = studySetId;
        }

        public String getTopic() { return topic; }
        public void setTopic(String topic) { this.topic = topic; }
        public Integer getCount() { return count; }
        public void setCount(Integer count) { this.count = count; }
        public UUID getStudySetId() { return studySetId; }
        public void setStudySetId(UUID studySetId) { this.studySetId = studySetId; }
    }

    public static class AssistCardRequest {
        private String action;
        private String text;
        private String front;
        private String back;

        public AssistCardRequest() {}
        public AssistCardRequest(String action, String text) {
            this.action = action;
            this.text = text;
        }

        public String getAction() { return action; }
        public void setAction(String action) { this.action = action; }
        public String getText() { return text; }
        public void setText(String text) { this.text = text; }
        public String getFront() { return front; }
        public void setFront(String front) { this.front = front; }
        public String getBack() { return back; }
        public void setBack(String back) { this.back = back; }
    }
}
