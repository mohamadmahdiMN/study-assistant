package com.studyield.backend.service;

import com.studyield.backend.dto.ContentDtos.CreateFlashcardRequest;
import com.studyield.backend.entity.Flashcard;
import com.studyield.backend.entity.StudySet;
import com.studyield.backend.repository.FlashcardRepository;
import com.studyield.backend.repository.StudySetRepository;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@SuppressWarnings("null")
public class FlashcardService {

    private final FlashcardRepository flashcardRepository;
    private final StudySetRepository studySetRepository;

    public FlashcardService(FlashcardRepository flashcardRepository, StudySetRepository studySetRepository) {
        this.flashcardRepository = flashcardRepository;
        this.studySetRepository = studySetRepository;
    }

    @Transactional(readOnly = true)
    public List<Flashcard> getStudySetFlashcards(@NonNull UUID studySetId) {
        return flashcardRepository.findByStudySet_Id(studySetId);
    }

    @Transactional
    public Flashcard createFlashcard(@NonNull UUID studySetId, @NonNull CreateFlashcardRequest req) {
        StudySet studySet = studySetRepository.findById(studySetId)
                .orElseThrow(() -> new IllegalArgumentException("Study set not found with ID: " + studySetId));

        Flashcard card = Flashcard.builder()
                .studySet(studySet)
                .front(req.getFront())
                .back(req.getBack())
                .hint(req.getNotes())
                .tagsJson(req.getTagsJson())
                .intervalDays(1)
                .repetitions(0)
                .easeFactor(2.5)
                .nextReviewAt(LocalDateTime.now())
                .build();

        return Objects.requireNonNull(flashcardRepository.save(card));
    }

    @Transactional
    public Flashcard updateFlashcard(@NonNull UUID id, @NonNull CreateFlashcardRequest req) {
        Flashcard card = flashcardRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Flashcard not found with ID: " + id));

        if (req.getFront() != null) card.setFront(req.getFront());
        if (req.getBack() != null) card.setBack(req.getBack());
        if (req.getNotes() != null) card.setHint(req.getNotes());
        if (req.getTagsJson() != null) card.setTagsJson(req.getTagsJson());

        return Objects.requireNonNull(flashcardRepository.save(card));
    }

    @Transactional
    public Flashcard reviewFlashcard(@NonNull UUID id, Integer rating) {
        Flashcard card = flashcardRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Flashcard not found with ID: " + id));

        int reps = card.getRepetitions() + 1;
        card.setRepetitions(reps);
        card.setLastReviewedAt(LocalDateTime.now());
        card.setNextReviewAt(LocalDateTime.now().plusDays(card.getIntervalDays() * (rating != null ? rating : 1)));

        return Objects.requireNonNull(flashcardRepository.save(card));
    }

    @Transactional
    public void deleteFlashcard(@NonNull UUID id) {
        flashcardRepository.deleteById(id);
    }
}
