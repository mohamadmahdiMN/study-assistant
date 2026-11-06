package com.studyield.backend.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.UUID;

public class ContentDtos {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CreateStudySetRequest {
        private String title;
        private String description;
        private Boolean isPublic;
        private Object tags;
        private String tagsJson;
        private String coverImageUrl;
        private String examDate;
        private String examSubject;

        public CreateStudySetRequest() {}
        public CreateStudySetRequest(String title, String description, Boolean isPublic, String tagsJson, String coverImageUrl) {
            this.title = title;
            this.description = description;
            this.isPublic = isPublic;
            this.tagsJson = tagsJson;
            this.coverImageUrl = coverImageUrl;
        }

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public Boolean getIsPublic() { return isPublic; }
        public void setIsPublic(Boolean isPublic) { this.isPublic = isPublic; }
        /** Accepts ["a","b"] or "[\"a\",\"b\"]" — the entity always stores a JSON string. */
        public String getTagsJson() {
            if (tagsJson != null) {
                return tagsJson;
            }
            if (tags instanceof java.util.List<?> list) {
                StringBuilder sb = new StringBuilder("[");
                boolean first = true;
                for (Object t : list) {
                    if (!first) sb.append(",");
                    sb.append("\"").append(t.toString().replace("\"", "'")).append("\"");
                    first = false;
                }
                sb.append("]");
                return sb.toString();
            }
            return "[]";
        }
        public void setTagsJson(String tagsJson) { this.tagsJson = tagsJson; }
        public Object getTags() { return tags; }
        public void setTags(Object tags) { this.tags = tags; }
        public String getCoverImageUrl() { return coverImageUrl; }
        public void setCoverImageUrl(String coverImageUrl) { this.coverImageUrl = coverImageUrl; }
        public String getExamDate() { return examDate; }
        public void setExamDate(String examDate) { this.examDate = examDate; }
        public String getExamSubject() { return examSubject; }
        public void setExamSubject(String examSubject) { this.examSubject = examSubject; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CreateFlashcardRequest {
        private String front;
        private String back;
        private String notes;
        private Object tags;
        private String tagsJson;

        public CreateFlashcardRequest() {}
        public CreateFlashcardRequest(String front, String back, String notes, String tagsJson) {
            this.front = front;
            this.back = back;
            this.notes = notes;
            this.tagsJson = tagsJson;
        }

        public String getFront() { return front; }
        public void setFront(String front) { this.front = front; }
        public String getBack() { return back; }
        public void setBack(String back) { this.back = back; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
        /** Accepts ["a","b"] or "[\"a\",\"b\"]" — the entity always stores a JSON string. */
        public String getTagsJson() {
            if (tagsJson != null) {
                return tagsJson;
            }
            if (tags instanceof java.util.List<?> list) {
                StringBuilder sb = new StringBuilder("[");
                boolean first = true;
                for (Object t : list) {
                    if (!first) sb.append(",");
                    sb.append("\"").append(t.toString().replace("\"", "'")).append("\"");
                    first = false;
                }
                sb.append("]");
                return sb.toString();
            }
            return "[]";
        }
        public void setTagsJson(String tagsJson) { this.tagsJson = tagsJson; }
        public Object getTags() { return tags; }
        public void setTags(Object tags) { this.tags = tags; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ReviewFlashcardRequest {
        private Integer rating;
        private Integer difficulty;

        public ReviewFlashcardRequest() {}
        public ReviewFlashcardRequest(Integer rating, Integer difficulty) {
            this.rating = rating;
            this.difficulty = difficulty;
        }

        public Integer getRating() { return rating; }
        public void setRating(Integer rating) { this.rating = rating; }
        public Integer getDifficulty() { return difficulty; }
        public void setDifficulty(Integer difficulty) { this.difficulty = difficulty; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CreateNoteRequest {
        private UUID studySetId;
        private Object studySet;
        private String title;
        private String content;
        private Boolean isPinned;
        private Object tags;
        private String tagsJson;
        private String color;
        private String summary;
        private String sourceType;
        private String sourceUrl;

        public CreateNoteRequest() {}
        public CreateNoteRequest(UUID studySetId, String title, String content, Boolean isPinned, String tagsJson) {
            this.studySetId = studySetId;
            this.title = title;
            this.content = content;
            this.isPinned = isPinned;
            this.tagsJson = tagsJson;
        }

        public UUID getStudySetId() {
            if (studySetId != null) {
                return studySetId;
            }
            if (studySet instanceof String s && !s.isBlank()) {
                try {
                    return UUID.fromString(s);
                } catch (IllegalArgumentException ignored) {
                    return null;
                }
            }
            return null;
        }
        public void setStudySetId(UUID studySetId) { this.studySetId = studySetId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public Boolean getIsPinned() { return isPinned; }
        public void setIsPinned(Boolean isPinned) { this.isPinned = isPinned; }
        /** Accepts ["a","b"] or "[\"a\",\"b\"]" — the entity always stores a JSON string. */
        public String getTagsJson() {
            if (tagsJson != null) {
                return tagsJson;
            }
            if (tags instanceof java.util.List<?> list) {
                StringBuilder sb = new StringBuilder("[");
                boolean first = true;
                for (Object t : list) {
                    if (!first) sb.append(",");
                    sb.append("\"").append(t.toString().replace("\"", "'")).append("\"");
                    first = false;
                }
                sb.append("]");
                return sb.toString();
            }
            return "[]";
        }
        public void setTagsJson(String tagsJson) { this.tagsJson = tagsJson; }
        public Object getTags() { return tags; }
        public void setTags(Object tags) { this.tags = tags; }
        public String getColor() { return color; }
        public void setColor(String color) { this.color = color; }
        public String getSummary() { return summary; }
        public void setSummary(String summary) { this.summary = summary; }
        public String getSourceType() { return sourceType; }
        public void setSourceType(String sourceType) { this.sourceType = sourceType; }
        public String getSourceUrl() { return sourceUrl; }
        public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }
    }

    public static class ExtractContentRequest {
        private String type;
        private String url;
        private String content;

        public ExtractContentRequest() {}
        public ExtractContentRequest(String type, String url, String content) {
            this.type = type;
            this.url = url;
            this.content = content;
        }

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
    }
}
