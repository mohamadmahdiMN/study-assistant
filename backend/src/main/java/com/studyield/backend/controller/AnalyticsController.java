package com.studyield.backend.controller;

import com.studyield.backend.entity.CardReview;
import com.studyield.backend.repository.*;
import jakarta.persistence.*;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/analytics")
public class AnalyticsController {
    @PersistenceContext private EntityManager em;
    private final QuizAttemptRepository quizzes;
    private final ExamAttemptRepository exams;
    private final FlashcardRepository cards;

    public AnalyticsController(QuizAttemptRepository quizzes, ExamAttemptRepository exams, FlashcardRepository cards) {
        this.quizzes = quizzes;
        this.exams = exams;
        this.cards = cards;
    }

    private static class Day {
        int seconds, reviews, recalled, attempts;
        double scores;
        int minutes() { return (seconds+59)/60; }
    }

    private TreeMap<LocalDate, Day> history(UUID user, List<CardReview> reviews) {
        var days = new TreeMap<LocalDate,Day>();
        for (var r : reviews) {
            var day = days.computeIfAbsent(r.reviewedOn, d -> new Day());
            day.reviews++;
            if (r.recalled) day.recalled++;
            day.seconds += r.seconds;
        }
        for (var a : quizzes.findByUser_IdOrderByStartedAtDesc(user)) {
            var day = days.computeIfAbsent(a.getStartedAt().toLocalDate(), d -> new Day());
            day.attempts++;
            day.scores += a.getScore();
            day.seconds += a.getTimeSpent();
        }
        for (var a : exams.findByUser_IdOrderByStartedAtDesc(user)) {
            var day = days.computeIfAbsent(a.getStartedAt().toLocalDate(), d -> new Day());
            day.attempts++;
            day.scores += a.getScore();
            day.seconds += Objects.requireNonNullElse(a.getTimeTakenSeconds(),0);
        }
        return days;
    }

    @GetMapping({"/me","/me/activity","/me/performance"})
    public Object analytics(Principal principal, @RequestParam(defaultValue="30d") String range,
                            jakarta.servlet.http.HttpServletRequest request) {
        var id = UUID.fromString(principal.getName());
        var reviews = em.createQuery("from CardReview where user.id=:id",CardReview.class)
                .setParameter("id",id).getResultList();
        var days = history(id,reviews);
        var today = LocalDate.now();
        var start = switch (range) {
            case "7d" -> today.minusDays(6);
            case "90d" -> today.minusDays(89);
            case "all" -> days.isEmpty() ? today : days.firstKey();
            default -> today.minusDays(29);
        };
        if (request.getRequestURI().endsWith("/activity")) {
            return start.datesUntil(today.plusDays(1)).map(date -> {
                var day = days.getOrDefault(date,new Day());
                return Map.of("date",date,"sessions",day.attempts+day.reviews,"cardsReviewed",day.reviews,"studyMinutes",day.minutes());
            }).toList();
        }
        var span = days.tailMap(start).values();
        int attempts = span.stream().mapToInt(d->d.attempts).sum();
        int count = span.stream().mapToInt(d->d.reviews).sum();
        double score = span.stream().mapToDouble(d->d.scores).sum()/Math.max(attempts,1);
        if (request.getRequestURI().endsWith("/performance")) {
            Map<String,Integer> status = new LinkedHashMap<>(Map.of("New",0,"Learning",0,"Review",0,"Mastered",0));
            for (var card : cards.findByStudySet_User_Id(id)) {
                status.merge(card.getLastReviewedAt()==null ? "New" : card.getRepetitions()<2 ? "Learning"
                        : card.getRepetitions()<5 ? "Review" : "Mastered",1,Integer::sum);
            }
            var curve = reviews.stream().filter(r->!r.reviewedOn.isBefore(start)).collect(Collectors.groupingBy(
                    r->r.intervalDays, TreeMap::new, Collectors.averagingInt(r->r.recalled?100:0)));
            var averages = span.stream().filter(d->d.attempts>0).map(d->d.scores/d.attempts).toList();
            return Map.of("accuracy",count==0?Math.round(score):Math.round(100.0*span.stream().mapToInt(d->d.recalled).sum()/count),
                    "improvementRate", averages.isEmpty()?0:Math.round(averages.getLast()-averages.getFirst()),
                    "cardsByStatus",status,"retentionCurve",curve.entrySet().stream()
                        .map(e->Map.of("day",e.getKey(),"retention",Math.round(e.getValue()))).toList());
        }
        int streak=0, longest=0;
        LocalDate previous=null;
        for (var date: days.keySet()) {
            streak = date.minusDays(1).equals(previous) ? streak+1 : 1;
            longest = Math.max(longest,streak);
            previous = date;
        }
        return Map.of("totalStudyTime",(span.stream().mapToInt(d->d.seconds).sum()+59)/60,
                "cardsReviewed",count,"quizzesTaken",attempts,"avgScore",Math.round(score),
                "longestStreak",longest,"currentStreak",previous==null||previous.isBefore(today.minusDays(1))?0:streak);
    }
}
