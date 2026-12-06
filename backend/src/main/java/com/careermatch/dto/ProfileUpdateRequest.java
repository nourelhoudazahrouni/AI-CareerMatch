package com.careermatch.dto;

import jakarta.validation.constraints.NotBlank;

/** Modification du profil par l'étudiant lui-même (l'email ne change pas). */
public record ProfileUpdateRequest(
    @NotBlank(message = "First name is required") String firstname,
    @NotBlank(message = "Last name is required") String lastname,
    @NotBlank(message = "Add at least one skill") String skills
) {}
