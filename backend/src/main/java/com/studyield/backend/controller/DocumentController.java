package com.studyield.backend.controller;

import com.studyield.backend.entity.DocumentEntity;
import com.studyield.backend.security.JwtTokenProvider;
import com.studyield.backend.service.DocumentService;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping("/documents")
@CrossOrigin
@SuppressWarnings("null")
public class DocumentController {

    private final DocumentService documentService;
    private final JwtTokenProvider tokenProvider;

    public DocumentController(DocumentService documentService, JwtTokenProvider tokenProvider) {
        this.documentService = documentService;
        this.tokenProvider = tokenProvider;
    }

    @NonNull
    private UUID extractUserId(String bearerToken) {
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return Objects.requireNonNull(tokenProvider.getUserIdFromJWT(bearerToken.substring(7)));
        }
        throw new IllegalArgumentException("Unauthorized");
    }

    @GetMapping
    public ResponseEntity<List<DocumentEntity>> listDocuments(@RequestHeader("Authorization") @NonNull String token) {
        UUID userId = extractUserId(token);
        return ResponseEntity.ok(documentService.getUserDocuments(userId));
    }

    @GetMapping("/study-set/{studySetId}")
    public ResponseEntity<List<DocumentEntity>> getByStudySet(@PathVariable @NonNull UUID studySetId) {
        return ResponseEntity.ok(documentService.getStudySetDocuments(studySetId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DocumentEntity> getDocument(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(documentService.getDocument(id));
    }

    @PostMapping
    public ResponseEntity<DocumentEntity> createDocument(@RequestHeader("Authorization") @NonNull String token, @RequestBody @NonNull Map<String, Object> body) {
        UUID userId = extractUserId(token);
        String title = (String) body.getOrDefault("title", "Uploaded Document");
        String fileName = (String) body.getOrDefault("fileName", title);
        String fileUrl = (String) body.getOrDefault("fileUrl", "");
        String text = (String) body.getOrDefault("text", "Extracted content...");
        UUID studySetId = body.get("studySetId") != null ? UUID.fromString((String) body.get("studySetId")) : null;

        return ResponseEntity.ok(documentService.createDocument(userId, studySetId, title, fileName, fileUrl, 2048L, "application/pdf", text));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDocument(@PathVariable @NonNull UUID id) {
        documentService.deleteDocument(id);
        return ResponseEntity.ok().build();
    }
}
