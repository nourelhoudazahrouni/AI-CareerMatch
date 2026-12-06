package com.careermatch.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import jakarta.validation.constraints.NotBlank;

@Entity
@Table(name = "internships")
public class Internship {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "title is required")
    private String title;
    @NotBlank(message = "company is required")
    private String company;
    @NotBlank(message = "location is required")
    private String location;
    @NotBlank(message = "requiredSkills is required")
    @Column(length = 1000)
    private String requiredSkills;

    @Column(length = 2000)
    private String description;

    // Recruteur propriétaire de l'offre (null si créée par l'administrateur)
    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "owner_id")
    private User owner;

    private LocalDateTime createdAt;

    public Internship() {
    }

    public Internship(String title, String company, String location, String requiredSkills) {
        this.title = title;
        this.company = company;
        this.location = location;
        this.requiredSkills = requiredSkills;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCompany() {
        return company;
    }

    public void setCompany(String company) {
        this.company = company;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getRequiredSkills() {
        return requiredSkills;
    }

    public void setRequiredSkills(String requiredSkills) {
        this.requiredSkills = requiredSkills;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public User getOwner() {
        return owner;
    }

    public void setOwner(User owner) {
        this.owner = owner;
    }

    /** Identifiant du recruteur, envoyé au navigateur à la place de l'objet User. */
    public Long getOwnerId() {
        return owner == null ? null : owner.getId();
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
