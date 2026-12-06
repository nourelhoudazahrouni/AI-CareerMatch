package com.careermatch.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Notification affichée à un utilisateur (ex. candidature acceptée). */
@Entity
@Table(name = "notifications")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(length = 500)
    private String message;

    // Lue ou non ("seen" car "read" est un mot réservé en SQL)
    private Boolean seen;

    private LocalDateTime createdAt;

    public Notification() {
    }

    public Notification(User user, String message) {
        this.user = user;
        this.message = message;
        this.seen = false;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public String getMessage() {
        return message;
    }

    public boolean isSeen() {
        return seen != null && seen;
    }

    public void setSeen(boolean seen) {
        this.seen = seen;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
