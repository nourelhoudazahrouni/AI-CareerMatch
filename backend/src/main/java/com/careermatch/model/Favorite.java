package com.careermatch.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Offre de stage ajoutée aux favoris par un étudiant. */
@Entity
@Table(name = "favorites")
public class Favorite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "student_id")
    private Student student;

    @ManyToOne(optional = false)
    @JoinColumn(name = "internship_id")
    private Internship internship;

    private LocalDateTime createdAt;

    public Favorite() {
    }

    public Favorite(Student student, Internship internship) {
        this.student = student;
        this.internship = internship;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Student getStudent() {
        return student;
    }

    public Internship getInternship() {
        return internship;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
