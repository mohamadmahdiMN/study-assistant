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

    @PostMapping("/sources")
    @org.springframework.transaction.annotation.Transactional
    public DocumentEntity source(java.security.Principal principal,@RequestBody Map<String,Object> body) {
        String kind = Objects.toString(body.get("type"),"file");
        if (!List.of("file","text","audio","handwriting","image","pdf").contains(kind)) throw new IllegalArgumentException("Invalid source type");
        String title = Objects.toString(body.get("title"),"Study source");
        var doc = documentService.createDocument(UUID.fromString(principal.getName()),UUID.fromString((String)body.get("studySetId")),
                title,(String)body.get("fileName"),"",body.get("fileSize") instanceof Number size ? size.longValue() : 0L,
                Objects.toString(body.get("mimeType"),"text/plain"),(String)body.get("extractedText"));
        doc.sourceKind = List.of("audio","handwriting").contains(kind) ? kind : "file";
        doc.flashcardsGenerated = body.get("flashcardsGenerated") instanceof Number n ? n.intValue() : 0;
        return doc;
    }

    @GetMapping("/{id}")
    public ResponseEntity<DocumentEntity> getDocument(@PathVariable @NonNull UUID id) {
        return ResponseEntity.ok(documentService.getDocument(id));
    }

    @org.springframework.beans.factory.annotation.Autowired
    private ContentExtractController extractor;

    @PostMapping(consumes="multipart/form-data")
    @org.springframework.transaction.annotation.Transactional
    public DocumentEntity upload(java.security.Principal principal, @RequestParam UUID studySetId,
            @RequestParam org.springframework.web.multipart.MultipartFile file) throws java.io.IOException {
        if (file.isEmpty()) throw new IllegalArgumentException("Empty upload");
        var name = Objects.requireNonNullElse(file.getOriginalFilename(),"document");
        var type = Objects.requireNonNullElse(file.getContentType(),"application/octet-stream");
        String text = "";
        if (!type.contains("msword") && !type.contains("wordprocessingml")) {
            text = Objects.requireNonNull(extractor.extractMultipart(file,null).getBody()).get("text").toString();
        }
        var doc = documentService.createDocument(UUID.fromString(principal.getName()),studySetId,name,name,"",file.getSize(),type,text);
        doc.original = file.getBytes();
        return doc;
    }

    @GetMapping("/{id}/download-url")
    public ResponseEntity<byte[]> download(@PathVariable UUID id) {
        var doc = documentService.getDocument(id);
        var bytes = doc.original != null ? doc.original : Objects.requireNonNullElse(doc.getExtractedText(),"").getBytes(java.nio.charset.StandardCharsets.UTF_8);
        return ResponseEntity.ok().header("Content-Disposition","attachment").header("Cache-Control","private, no-store")
                .contentType(org.springframework.http.MediaType.APPLICATION_OCTET_STREAM).body(bytes);
    }

    @PostMapping(consumes="application/json")
    public ResponseEntity<DocumentEntity> createDocument(@RequestHeader("Authorization") @NonNull String token, @RequestBody @NonNull Map<String, Object> body) {
        UUID userId = extractUserId(token);
        String title = (String) body.getOrDefault("title", "Uploaded Document");
        String fileName = (String) body.getOrDefault("fileName", title);
        String fileUrl = (String) body.getOrDefault("fileUrl", "");
        String text = (String) body.getOrDefault("text", "");
        UUID studySetId = body.get("studySetId") != null ? UUID.fromString((String) body.get("studySetId")) : null;

        return ResponseEntity.ok(documentService.createDocument(userId, studySetId, title, fileName, fileUrl, (long)text.getBytes(java.nio.charset.StandardCharsets.UTF_8).length, "text/plain", text));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDocument(@PathVariable @NonNull UUID id) {
        documentService.deleteDocument(id);
        return ResponseEntity.ok().build();
    }
}
