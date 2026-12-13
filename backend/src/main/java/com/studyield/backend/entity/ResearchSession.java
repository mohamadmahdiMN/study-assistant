package com.studyield.backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "research_sessions")
public class ResearchSession {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 1000)
    private String query;

    @Column(columnDefinition = "TEXT")
    private String resultsJson;

    @Column(length = org.hibernate.Length.LONG32)
    private String synthesizedReport;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private static final ObjectMapper MAPPER = new ObjectMapper();

    public ResearchSession() {}

    public ResearchSession(UUID id, User user, String query, String resultsJson, String synthesizedReport, LocalDateTime createdAt) {
        this.id = id;
        this.user = user;
        this.query = query;
        this.resultsJson = resultsJson;
        this.synthesizedReport = synthesizedReport;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    protected void onUpdate() { updatedAt = LocalDateTime.now(); }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    @JsonIgnore
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getQuery() { return query; }
    public void setQuery(String query) { this.query = query; }
    @JsonIgnore
    public String getResultsJson() { return resultsJson; }
    public void setResultsJson(String resultsJson) { this.resultsJson = resultsJson; }
    @JsonIgnore
    public String getSynthesizedReport() { return synthesizedReport; }
    public void setSynthesizedReport(String synthesizedReport) { this.synthesizedReport = synthesizedReport; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    // --- Frontend contract (derived, never stored separately) ---

    @Transient
    public String getUserId() { return user != null && user.getId() != null ? user.getId().toString() : null; }

    /** Synthesis runs synchronously inside create/start, so stored sessions are done. */
    @Transient
    public String getStatus() { return "completed"; }

    @Transient
    public String getSynthesis() { return synthesizedReport; }

    @Transient
    public String getDepth() {
        String d = envelope().path("depth").asText("standard").trim().toLowerCase();
        return ("quick".equals(d) || "comprehensive".equals(d)) ? d : "standard";
    }

    @Transient
    public List<String> getKnowledgeBaseIds() {
        List<String> out = new ArrayList<>();
        JsonNode ids = envelope().path("knowledgeBaseIds");
        if (ids.isArray()) {
            ids.forEach(n -> { if (!n.asText("").isBlank()) out.add(n.asText()); });
        }
        return out;
    }

    @Transient
    public Map<String, Object> getSettings() {
        JsonNode env = envelope();
        Map<String, Object> settings = new LinkedHashMap<>();
        List<String> sourceTypes = new ArrayList<>();
        JsonNode st = env.path("sourceTypes");
        if (st.isArray()) {
            st.forEach(n -> { if (!n.asText("").isBlank()) sourceTypes.add(n.asText()); });
        }
        if (sourceTypes.isEmpty()) {
            sourceTypes.add("web");
        }
        settings.put("sourceTypes", sourceTypes);
        String format = env.path("outputFormat").asText("detailed");
        settings.put("outputFormat", ("summary".equals(format) || "bullets".equals(format)) ? format : "detailed");
        return settings;
    }

    @Transient
    public List<Map<String, Object>> getSources() {
        List<Map<String, Object>> out = new ArrayList<>();
        JsonNode env = envelope();
        JsonNode arr = env.path("sources");
        if (!arr.isArray()) {
            // Legacy rows stored a bare sources array directly.
            arr = env.isArray() ? env : MAPPER.createArrayNode();
        }
        for (JsonNode s : arr) {
            Map<String, Object> m = new LinkedHashMap<>();
            String type = s.path("type").asText("web");
            m.put("type", ("knowledge_base".equals(type) || "web".equals(type)) ? type : "web");
            m.put("title", s.path("title").asText("Reference"));
            m.put("url", s.path("url").asText(null));
            m.put("content", s.path("content").asText(""));
            m.put("relevanceScore", s.path("relevanceScore").asDouble(0.8));
            out.add(m);
        }
        return out;
    }

    /** Parses the Markdown report into the outline shape the report page renders. */
    @Transient
    public Map<String, Object> getOutline() {
        if (synthesizedReport == null || synthesizedReport.isBlank()) {
            return null;
        }
        String title = query != null ? query : "Research Report";
        String executiveSummary = "";
        List<Map<String, Object>> sections = new ArrayList<>();
        String currentHeading = null;
        List<String> bodyLines = new ArrayList<>();
        List<String> pointLines = new ArrayList<>();

        List<String> lines = List.of(synthesizedReport.split("\\r?\\n"));
        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (line.startsWith("# ")) {
                String h = line.substring(2).trim();
                if (!h.isBlank() && (title.equals(query) || "Research Report".equals(title))) {
                    title = h;
                }
                continue;
            }
            if (line.startsWith("## ")) {
                flushSection(sections, currentHeading, bodyLines, pointLines);
                currentHeading = line.substring(3).trim();
                bodyLines = new ArrayList<>();
                pointLines = new ArrayList<>();
                continue;
            }
            if (currentHeading == null) {
                continue;
            }
            if (line.matches("(?i)^(\\d+[.)\\-:]|[-*\u2022])\\s+.+")) {
                pointLines.add(line.replaceAll("(?i)^(\\d+[.)\\-:]|[-*\u2022])\\s+", "").trim());
            } else if (!line.isBlank()) {
                bodyLines.add(line);
            }
        }
        flushSection(sections, currentHeading, bodyLines, pointLines);

        for (Map<String, Object> sec : sections) {
            if ("overview".equalsIgnoreCase(String.valueOf(sec.get("heading")))) {
                executiveSummary = String.valueOf(sec.get("content"));
                break;
            }
        }
        if (sections.isEmpty()) {
            return null;
        }
        Map<String, Object> outline = new LinkedHashMap<>();
        outline.put("title", title != null ? title : query);
        outline.put("executiveSummary", executiveSummary);
        outline.put("sections", sections);
        return outline;
    }

    private static void flushSection(List<Map<String, Object>> sections, String heading,
                                     List<String> bodyLines, List<String> pointLines) {
        if (heading == null || heading.isBlank()) {
            return;
        }
        Map<String, Object> sec = new LinkedHashMap<>();
        sec.put("heading", heading);
        sec.put("content", String.join("\n\n", bodyLines));
        List<String> points = pointLines.size() > 8 ? pointLines.subList(0, 8) : pointLines;
        sec.put("keyPoints", new ArrayList<>(points));
        sec.put("sources", new ArrayList<>());
        sections.add(sec);
    }

    private JsonNode envelope() {
        if (resultsJson == null || resultsJson.isBlank()) {
            return MAPPER.createObjectNode();
        }
        try {
            JsonNode node = MAPPER.readTree(resultsJson);
            return node != null ? node : MAPPER.createObjectNode();
        } catch (Exception ignored) {
            return MAPPER.createObjectNode();
        }
    }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private UUID id;
        private User user;
        private String query;
        private String resultsJson;
        private String synthesizedReport;
        private LocalDateTime createdAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder user(User user) { this.user = user; return this; }
        public Builder query(String query) { this.query = query; return this; }
        public Builder resultsJson(String resultsJson) { this.resultsJson = resultsJson; return this; }
        public Builder synthesizedReport(String synthesizedReport) { this.synthesizedReport = synthesizedReport; return this; }
        public Builder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }

        public ResearchSession build() {
            return new ResearchSession(id, user, query, resultsJson, synthesizedReport, createdAt);
        }
    }
}
