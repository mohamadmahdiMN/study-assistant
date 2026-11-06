package com.studyield.backend.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

public class ResearchDtos {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CreateResearchRequest {
        private String query;
        private List<String> knowledgeBaseIds;
        private String depth;
        private List<String> sourceTypes;
        private String outputFormat;

        public CreateResearchRequest() {}
        public CreateResearchRequest(String query, List<String> knowledgeBaseIds) {
            this.query = query;
            this.knowledgeBaseIds = knowledgeBaseIds;
        }

        public String getQuery() { return query; }
        public void setQuery(String query) { this.query = query; }
        public List<String> getKnowledgeBaseIds() { return knowledgeBaseIds; }
        public void setKnowledgeBaseIds(List<String> knowledgeBaseIds) { this.knowledgeBaseIds = knowledgeBaseIds; }
        public String getDepth() { return depth; }
        public void setDepth(String depth) { this.depth = depth; }
        public List<String> getSourceTypes() { return sourceTypes; }
        public void setSourceTypes(List<String> sourceTypes) { this.sourceTypes = sourceTypes; }
        public String getOutputFormat() { return outputFormat; }
        public void setOutputFormat(String outputFormat) { this.outputFormat = outputFormat; }
    }
}
