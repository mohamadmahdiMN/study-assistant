package com.studyield.backend.controller;

import com.studyield.backend.dto.ContentDtos.CreateFlashcardRequest;
import com.studyield.backend.entity.Flashcard;
import com.studyield.backend.service.FlashcardService;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.*;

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

    @PutMapping("/flashcards/{id}")
    public ResponseEntity<Flashcard> updateFlashcard(@PathVariable @NonNull UUID id, @RequestBody @NonNull CreateFlashcardRequest req) {
        return ResponseEntity.ok(flashcardService.updateFlashcard(id, req));
    }

    @PostMapping("/flashcards/{id}/review")
    public ResponseEntity<Flashcard> reviewFlashcard(@PathVariable @NonNull UUID id, @RequestBody @NonNull Map<String, Integer> body) {
        Integer rating = body.getOrDefault("rating", 3);
        return ResponseEntity.ok(flashcardService.reviewFlashcard(id, rating));
    }

    @DeleteMapping("/flashcards/{id}")
    public ResponseEntity<Void> deleteFlashcard(@PathVariable @NonNull UUID id) {
        flashcardService.deleteFlashcard(id);
        return ResponseEntity.ok().build();
    }
}
