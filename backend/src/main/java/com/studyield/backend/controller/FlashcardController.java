package com.studyield.backend.controller;

import com.studyield.backend.dto.ContentDtos.CreateFlashcardRequest;
import com.studyield.backend.dto.ContentDtos.ReviewFlashcardRequest;
import com.studyield.backend.entity.Flashcard;
import com.studyield.backend.service.FlashcardService;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@CrossOrigin
@SuppressWarnings("null")
public class FlashcardController {

    private final FlashcardService flashcardService;

    public FlashcardController(FlashcardService flashcardService) {
        this.flashcardService = flashcardService;
    }

    @GetMapping("/study-sets/{studySetId}/flashcards")
    public ResponseEntity<List<Flashcard>> getFlashcards(@PathVariable @NonNull UUID studySetId) {
        return ResponseEntity.ok(flashcardService.getStudySetFlashcards(studySetId));
    }

    @PostMapping("/study-sets/{studySetId}/flashcards")
    public ResponseEntity<Flashcard> createFlashcard(@PathVariable @NonNull UUID studySetId, @RequestBody @NonNull CreateFlashcardRequest req) {
        return ResponseEntity.ok(flashcardService.createFlashcard(studySetId, req));
    }

    /**
     * Bulk create used by the study-set create/edit flows. Accepts
     * {flashcards: [{front, back, notes?, tags?|tagsJson?}]} and persists each.
     */
    @PostMapping("/study-sets/{studySetId}/flashcards/bulk")
    public ResponseEntity<List<Flashcard>> bulkCreateFlashcards(@PathVariable @NonNull UUID studySetId,
                                                                @RequestBody(required = false) Map<String, Object> body) {
        List<Flashcard> created = new ArrayList<>();
        Object raw = body != null ? body.get("flashcards") : null;
        if (raw instanceof List<?> list) {
            for (Object o : list) {
                if (o instanceof Map<?, ?> m) {
                    Object front = m.get("front");
                    Object back = m.get("back");
                    if (front instanceof String fs && !fs.isBlank() && back instanceof String bs && !bs.isBlank()) {
                        CreateFlashcardRequest req = new CreateFlashcardRequest();
                        req.setFront(fs);
                        req.setBack(bs);
                        Object notes = m.get("notes");
                        if (notes instanceof String ns) {
                            req.setNotes(ns);
                        }
                        Object tags = m.get("tags");
                        if (tags instanceof List<?> tagList) {
                            StringBuilder sb = new StringBuilder("[");
                            boolean first = true;
                            for (Object t : tagList) {
                                if (!first) sb.append(",");
                                sb.append("\"").append(t.toString().replace("\"", "'")).append("\"");
                                first = false;
                            }
                            sb.append("]");
                            req.setTagsJson(sb.toString());
                        } else if (m.get("tagsJson") instanceof String tj) {
                            req.setTagsJson(tj);
                        }
                        created.add(flashcardService.createFlashcard(studySetId, req));
                    }
                }
            }
        }
        return ResponseEntity.ok(created);
    }

    @PutMapping("/flashcards/{id}")
    public ResponseEntity<Flashcard> updateFlashcard(@PathVariable @NonNull UUID id, @RequestBody @NonNull CreateFlashcardRequest req) {
        return ResponseEntity.ok(flashcardService.updateFlashcard(id, req));
    }

    @PostMapping("/flashcards/{id}/review")
    public ResponseEntity<Flashcard> reviewFlashcard(@PathVariable @NonNull UUID id, @RequestBody(required = false) Map<String, Object> body) {
        int rating = 3;
        if (body != null) {
            Object raw = body.get("rating");
            if (raw == null) {
                raw = body.get("quality");
            }
            if (raw instanceof Number n) {
                rating = n.intValue();
            } else if (raw instanceof String s) {
                try {
                    rating = Integer.parseInt(s.trim());
                } catch (NumberFormatException ignored) {
                    // keep default
                }
            }
            Object diff = body.get("difficulty");
            if (diff instanceof Number dn) {
                rating = Math.max(rating, dn.intValue());
            }
        }
        ReviewFlashcardRequest req = new ReviewFlashcardRequest();
        req.setRating(rating);
        return ResponseEntity.ok(flashcardService.reviewFlashcard(id, req.getRating(), body != null && body.get("seconds") instanceof Number n ? n.intValue() : 0));
    }

    @DeleteMapping("/flashcards/{id}")
    public ResponseEntity<Void> deleteFlashcard(@PathVariable @NonNull UUID id) {
        flashcardService.deleteFlashcard(id);
        return ResponseEntity.ok().build();
    }

    /** Cards due for review, scoped to the signed-in user. */
    @GetMapping("/flashcards/due")
    public ResponseEntity<List<Flashcard>> getDueFlashcards(org.springframework.security.core.Authentication authentication) {
        return ResponseEntity.ok(flashcardService.getDueFlashcards(UUID.fromString(authentication.getName())));
    }
}
