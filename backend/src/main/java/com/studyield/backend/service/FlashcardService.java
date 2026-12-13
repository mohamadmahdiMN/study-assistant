package com.studyield.backend.service;

import com.studyield.backend.security.ResourceAccess;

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

    @jakarta.persistence.PersistenceContext
    private jakarta.persistence.EntityManager em;
    private final FlashcardRepository flashcardRepository;
    private final StudySetRepository studySetRepository;

    public FlashcardService(FlashcardRepository flashcardRepository, StudySetRepository studySetRepository) {
        this.flashcardRepository = flashcardRepository;
        this.studySetRepository = studySetRepository;
    }

    @Transactional(readOnly = true)
    public List<Flashcard> getStudySetFlashcards(@NonNull UUID studySetId) {
        StudySet studySet = studySetRepository.findById(studySetId).orElseThrow(() -> new IllegalArgumentException("Study set not found"));
        ResourceAccess.requireOwner(studySet.getUser().getId());
        return flashcardRepository.findByStudySet_Id(studySetId);
    }

    @Transactional
    public Flashcard createFlashcard(@NonNull UUID studySetId, @NonNull CreateFlashcardRequest req) {
        if (req.getFront() == null || req.getFront().isBlank() || req.getBack() == null || req.getBack().isBlank()) throw new IllegalArgumentException("Flashcard question and answer are required");
        StudySet studySet = studySetRepository.findById(studySetId)
                .orElseThrow(() -> new IllegalArgumentException("Study set not found with ID: " + studySetId));

        ResourceAccess.requireOwner(studySet.getUser().getId());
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

        ResourceAccess.requireOwner(card.getStudySet().getUser().getId());
        if (req.getFront() != null) card.setFront(req.getFront());
        if (req.getBack() != null) card.setBack(req.getBack());
        if (req.getNotes() != null) card.setHint(req.getNotes());
        if (req.getTagsJson() != null) card.setTagsJson(req.getTagsJson());

        return Objects.requireNonNull(flashcardRepository.save(card));
    }

    @Transactional
    public Flashcard reviewFlashcard(@NonNull UUID id, Integer rating, int seconds) {
        Flashcard card = flashcardRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Flashcard not found with ID: " + id));

        ResourceAccess.requireOwner(card.getStudySet().getUser().getId());
        int quality = rating != null ? rating : 3;
        if (quality < 0 || quality > 5) throw new IllegalArgumentException("Review quality must be between 0 and 5");
        card.getStudySet().getUser().studied(10);
        em.persist(new com.studyield.backend.entity.CardReview(card.getStudySet().getUser(), quality >= 3, seconds, card.getIntervalDays()));
        int reps = quality < 3 ? 0 : card.getRepetitions() + 1;
        int interval = quality < 3 || reps == 1 ? 1 : reps == 2 ? 6 : Math.max(1, (int) Math.round(card.getIntervalDays() * card.getEaseFactor()));
        card.setEaseFactor(Math.max(1.3, card.getEaseFactor() + 0.1 - (5 - quality) * (0.08 + (5 - quality) * 0.02)));
        card.setIntervalDays(interval);
        card.setRepetitions(reps);
        card.setLastReviewedAt(LocalDateTime.now());
        card.setNextReviewAt(LocalDateTime.now().plusDays(interval));

        return Objects.requireNonNull(flashcardRepository.save(card));
    }

    @Transactional
    public void deleteFlashcard(@NonNull UUID id) {
        Flashcard card = flashcardRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Flashcard not found"));
        ResourceAccess.requireOwner(card.getStudySet().getUser().getId());
        flashcardRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<Flashcard> getDueFlashcards(UUID userId) {
        LocalDateTime now = LocalDateTime.now();
        return flashcardRepository.findByStudySet_User_Id(userId).stream()
                .filter(card -> card.getNextReviewAt() == null || !card.getNextReviewAt().isAfter(now)).toList();
    }
}
