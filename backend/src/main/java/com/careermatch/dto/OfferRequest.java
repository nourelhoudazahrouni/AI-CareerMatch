package com.careermatch.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Offre créée ou modifiée par un recruteur (l'entreprise est ajoutée automatiquement). */
public record OfferRequest(
    @NotBlank(message = "Title is required") @Size(max = 150, message = "Title is too long") String title,
    @NotBlank(message = "Location is required") String location,
    @NotBlank(message = "Add at least one required skill") @Size(max = 1000, message = "Too many skills") String requiredSkills,
    @Size(max = 2000, message = "The description must be at most 2000 characters") String description
) {}
