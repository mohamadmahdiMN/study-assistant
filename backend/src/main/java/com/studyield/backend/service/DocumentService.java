package com.studyield.backend.service;

import com.studyield.backend.entity.DocumentEntity;
import com.studyield.backend.entity.User;
import com.studyield.backend.repository.DocumentRepository;
import com.studyield.backend.repository.UserRepository;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@SuppressWarnings("null")
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;

    public DocumentService(DocumentRepository documentRepository, UserRepository userRepository) {
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<DocumentEntity> getUserDocuments(@NonNull UUID userId) {
        return documentRepository.findByUser_IdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public List<DocumentEntity> getStudySetDocuments(UUID studySetId) {
        return Collections.emptyList();
    }

    @Transactional(readOnly = true)
    public DocumentEntity getDocument(@NonNull UUID id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Document not found with ID: " + id));
    }

    @Transactional
    public DocumentEntity createDocument(@NonNull UUID userId, UUID studySetId, String title, String fileName, String fileUrl, Long fileSize, String mimeType, String text) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));

        DocumentEntity doc = DocumentEntity.builder()
                .user(user)
                .filename(title != null ? title : "document")
                .originalFilename(fileName != null ? fileName : title)
                .fileType(mimeType != null ? mimeType : "application/pdf")
                .fileSize(fileSize != null ? fileSize : 1024L)
                .storagePath(fileUrl != null ? fileUrl : "")
                .status("completed")
                .extractedText(text)
                .build();

        return Objects.requireNonNull(documentRepository.save(doc));
    }

    @Transactional
    public void deleteDocument(@NonNull UUID id) {
        documentRepository.deleteById(id);
    }
}
