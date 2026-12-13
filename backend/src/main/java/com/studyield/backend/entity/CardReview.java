package com.studyield.backend.entity;

import jakarta.persistence.*;
import java.util.UUID;
import java.time.LocalDate;

@Entity
public class CardReview {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(optional=false) private User user;
    public LocalDate reviewedOn;
    public boolean recalled;
    public int seconds;
    public int intervalDays;

    protected CardReview() {}
    public CardReview(User user, boolean recalled, int seconds, int intervalDays) {
        this.user = user;
        this.reviewedOn = LocalDate.now();
        this.recalled = recalled;
        this.seconds = Math.clamp(seconds, 0, 900);
        this.intervalDays = intervalDays;
    }
}
