package com.careermatch.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;

/** Entreprise d'un recruteur (profil entreprise). */
@Entity
@Table(name = "companies")
public class Company {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Company name is required")
    private String name;

    private String sector;

    private String location;

    private String website;

    @Column(length = 1000)
    private String description;

    public Company() {
    }

    public Company(String name, String sector, String location) {
        this.name = name;
        this.sector = sector;
        this.location = location;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSector() {
        return sector;
    }

    public void setSector(String sector) {
        this.sector = sector;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getWebsite() {
        return website;
    }

    public void setWebsite(String website) {
        this.website = website;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
