package com.careermatch.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Historique des actions importantes (affiché à l'administrateur). */
@Entity
@Table(name = "activity_logs")
public class ActivityLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String actor;

    private String action;

    @Column(length = 500)
    private String details;

    private LocalDateTime createdAt;

    public ActivityLog() {
    }

    public ActivityLog(String actor, String action, String details) {
        this.actor = actor;
        this.action = action;
        this.details = details;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getActor() {
        return actor;
    }

    public String getAction() {
        return action;
    }

    public String getDetails() {
        return details;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
