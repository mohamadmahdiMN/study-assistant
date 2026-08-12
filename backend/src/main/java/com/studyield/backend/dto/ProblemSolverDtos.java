package com.studyield.backend.dto;

public class ProblemSolverDtos {

    public static class SolveProblemRequest {
        private String problem;
        private String subject;
        private String imageUrl;

        public SolveProblemRequest() {}
        public SolveProblemRequest(String problem, String subject, String imageUrl) {
            this.problem = problem;
            this.subject = subject;
            this.imageUrl = imageUrl;
        }

        public String getProblem() { return problem; }
        public void setProblem(String problem) { this.problem = problem; }
        public String getSubject() { return subject; }
        public void setSubject(String subject) { this.subject = subject; }
        public String getImageUrl() { return imageUrl; }
        public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    }

    public static class ChatMessageRequest {
        private String message;
        public ChatMessageRequest() {}
        public ChatMessageRequest(String message) { this.message = message; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }
}
