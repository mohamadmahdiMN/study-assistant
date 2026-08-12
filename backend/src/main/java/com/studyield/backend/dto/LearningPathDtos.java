package com.studyield.backend.dto;

public class LearningPathDtos {

    public static class CreateLearningPathRequest {
        private String title;
        private String description;
        private String subject;
        private String difficulty;
        private Integer estimatedHours;

        public CreateLearningPathRequest() {}
        public CreateLearningPathRequest(String title, String description, String subject, String difficulty, Integer estimatedHours) {
            this.title = title;
            this.description = description;
            this.subject = subject;
            this.difficulty = difficulty;
            this.estimatedHours = estimatedHours;
        }

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getSubject() { return subject; }
        public void setSubject(String subject) { this.subject = subject; }
        public String getDifficulty() { return difficulty; }
        public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
        public Integer getEstimatedHours() { return estimatedHours; }
        public void setEstimatedHours(Integer estimatedHours) { this.estimatedHours = estimatedHours; }
    }
}
