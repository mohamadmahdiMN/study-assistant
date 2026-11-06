package com.studyield.backend.service;

import com.studyield.backend.dto.ContentDtos.CreateNoteRequest;
import com.studyield.backend.entity.Note;
import com.studyield.backend.entity.StudySet;
import com.studyield.backend.entity.User;
import com.studyield.backend.repository.NoteRepository;
import com.studyield.backend.repository.StudySetRepository;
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
public class NoteService {

    private final NoteRepository noteRepository;
    private final UserRepository userRepository;
    private final StudySetRepository studySetRepository;

    public NoteService(NoteRepository noteRepository, UserRepository userRepository, StudySetRepository studySetRepository) {
        this.noteRepository = noteRepository;
        this.userRepository = userRepository;
        this.studySetRepository = studySetRepository;
    }

    @Transactional(readOnly = true)
    public List<Note> getUserNotes(@NonNull UUID userId) {
        return noteRepository.findByUser_IdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public List<Note> getStudySetNotes(UUID studySetId) {
        if (studySetId == null) {
            return Collections.emptyList();
        }
        return noteRepository.findByStudySet_IdOrderByCreatedAtDesc(studySetId);
    }

    @Transactional(readOnly = true)
    public Note getNote(@NonNull UUID id) {
        return noteRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Note not found with ID: " + id));
    }

    @Transactional
    public Note createNote(@NonNull UUID userId, @NonNull CreateNoteRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));

        StudySet studySet = null;
        if (req.getStudySetId() != null) {
            studySet = studySetRepository.findById(req.getStudySetId()).orElse(null);
        }

        Note note = Note.builder()
                .user(user)
                .studySet(studySet)
                .title(req.getTitle())
                .content(req.getContent())
                .isPinned(req.getIsPinned() != null ? req.getIsPinned() : false)
                .tagsJson(req.getTagsJson())
                .build();

        return Objects.requireNonNull(noteRepository.save(note));
    }

    @Transactional
    public Note updateNote(@NonNull UUID id, @NonNull CreateNoteRequest req) {
        Note note = getNote(id);
        if (req.getTitle() != null) note.setTitle(req.getTitle());
        if (req.getContent() != null) note.setContent(req.getContent());
        if (req.getIsPinned() != null) note.setIsPinned(req.getIsPinned());
        if (req.getTagsJson() != null) note.setTagsJson(req.getTagsJson());

        return Objects.requireNonNull(noteRepository.save(note));
    }

    @Transactional
    public void deleteNote(@NonNull UUID id) {
        noteRepository.deleteById(id);
    }

    @Transactional
    public Note togglePin(@NonNull UUID id) {
        Note note = getNote(id);
        note.setIsPinned(!(note.getIsPinned() != null && note.getIsPinned()));
        return Objects.requireNonNull(noteRepository.save(note));
    }
}
