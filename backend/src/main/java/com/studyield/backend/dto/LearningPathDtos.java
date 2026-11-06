package com.studyield.backend.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

public class LearningPathDtos {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CreateLearningPathRequest {
        private String title;
        private String topic;
        private String description;
        private String subject;
        private String difficulty;
        private String currentLevel;
        private String targetLevel;
        private Integer estimatedHours;
        private Integer availableHoursPerWeek;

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
        public String getTopic() { return topic; }
        public void setTopic(String topic) { this.topic = topic; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getSubject() { return subject; }
        public void setSubject(String subject) { this.subject = subject; }
        public String getDifficulty() { return difficulty; }
        public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
        public String getCurrentLevel() { return currentLevel; }
        public void setCurrentLevel(String currentLevel) { this.currentLevel = currentLevel; }
        public String getTargetLevel() { return targetLevel; }
        public void setTargetLevel(String targetLevel) { this.targetLevel = targetLevel; }
        public Integer getEstimatedHours() { return estimatedHours; }
        public void setEstimatedHours(Integer estimatedHours) { this.estimatedHours = estimatedHours; }
        public Integer getAvailableHoursPerWeek() { return availableHoursPerWeek; }
        public void setAvailableHoursPerWeek(Integer availableHoursPerWeek) { this.availableHoursPerWeek = availableHoursPerWeek; }

        public String effectiveTitle() {
            if (title != null && !title.isBlank()) return title;
            if (topic != null && !topic.isBlank()) return "Master " + topic;
            return "My Learning Path";
        }

        public String effectiveSubject() {
            if (subject != null && !subject.isBlank()) return subject;
            if (topic != null && !topic.isBlank()) return topic;
            return "Computer Science";
        }

        public String effectiveDifficulty() {
            if (difficulty != null && !difficulty.isBlank()) return difficulty;
            if (currentLevel != null && !currentLevel.isBlank()) return currentLevel;
            return "beginner";
        }
    }
}
