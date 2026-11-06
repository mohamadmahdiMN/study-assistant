package com.studyield.backend.controller;

import com.studyield.backend.dto.ContentDtos.CreateNoteRequest;
import com.studyield.backend.entity.Note;
import com.studyield.backend.security.JwtTokenProvider;
import com.studyield.backend.service.NoteService;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@RestController
@CrossOrigin
@SuppressWarnings("null")
public class NoteController {

    private final NoteService noteService;
    private final JwtTokenProvider tokenProvider;

    public NoteController(NoteService noteService, JwtTokenProvider tokenProvider) {
        this.noteService = noteService;
        this.tokenProvider = tokenProvider;
    }

    @NonNull
    private UUID extractUserId(String bearerToken) {
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return Objects.requireNonNull(tokenProvider.getUserIdFromJWT(bearerToken.substring(7)));
        }
        throw new IllegalArgumentException("Unauthorized");
    }

    @GetMapping("/study-sets/{studySetId}/notes")
    public ResponseEntity<List<Note>> getStudySetNotes(@PathVariable @NonNull UUID studySetId) {
        return ResponseEntity.ok(noteService.getStudySetNotes(studySetId));
    }

    @PostMapping("/study-sets/{studySetId}/notes")
    public ResponseEntity<Note> createStudySetNote(@RequestHeader("Authorization") @NonNull String token, @PathVariable @NonNull UUID studySetId, @RequestBody @NonNull CreateNoteRequest req) {
        UUID userId = extractUserId(token);
        req.setStudySetId(studySetId);
        return ResponseEntity.ok(noteService.createNote(userId, req));
    }

    @GetMapping("/notes/{id}")
    public ResponseEntity<Note> getNote(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(noteService.getNote(id));
    }

    /** Toggle pin — the frontend posts here with an empty body. */
    @PostMapping("/notes/{id}/pin")
    public ResponseEntity<Note> togglePin(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(noteService.togglePin(id));
    }

    @PostMapping("/notes/{id}/pin/toggle")
    public ResponseEntity<Note> togglePinAlias(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(noteService.togglePin(id));
    }

    @PutMapping("/notes/{id}")
    public ResponseEntity<Note> updateNote(@PathVariable @NonNull UUID id, @RequestBody @NonNull CreateNoteRequest req) {
        return ResponseEntity.ok(noteService.updateNote(id, req));
    }

    @DeleteMapping("/notes/{id}")
    public ResponseEntity<Void> deleteNote(@PathVariable @NonNull UUID id) {
        noteService.deleteNote(id);
        return ResponseEntity.ok().build();
    }
}
