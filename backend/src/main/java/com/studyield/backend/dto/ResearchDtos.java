package com.studyield.backend.dto;

import java.util.List;

public class ResearchDtos {

    public static class CreateResearchRequest {
        private String query;
        private List<String> knowledgeBaseIds;

        public CreateResearchRequest() {}
        public CreateResearchRequest(String query, List<String> knowledgeBaseIds) {
            this.query = query;
            this.knowledgeBaseIds = knowledgeBaseIds;
        }

        public String getQuery() { return query; }
        public void setQuery(String query) { this.query = query; }
        public List<String> getKnowledgeBaseIds() { return knowledgeBaseIds; }
        public void setKnowledgeBaseIds(List<String> knowledgeBaseIds) { this.knowledgeBaseIds = knowledgeBaseIds; }
    }
}
