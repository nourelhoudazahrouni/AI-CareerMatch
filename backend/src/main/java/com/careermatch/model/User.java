package com.careermatch.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Compte utilisateur (connexion).
 * Un compte STUDENT est relié à sa fiche Student (profil + compétences).
 * Un compte RECRUITER est relié à son entreprise (Company).
 * Un compte ADMIN n'a ni fiche Student ni entreprise.
 * Le mot de passe n'est jamais stocké en clair : seulement son empreinte (hash).
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @OneToOne
    @JoinColumn(name = "student_id")
    private Student student;

    @OneToOne
    @JoinColumn(name = "company_id")
    private Company company;

    // Compte actif ? (null = actif, pour les comptes créés avant cette colonne)
    private Boolean active;

    private LocalDateTime createdAt;

    public User() {
    }

    public User(String email, String passwordHash, Role role, Student student) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.student = student;
        this.active = true;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public Student getStudent() {
        return student;
    }

    public void setStudent(Student student) {
        this.student = student;
    }

    public Company getCompany() {
        return company;
    }

    public void setCompany(Company company) {
        this.company = company;
    }

    public boolean isActive() {
        return active == null || active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
