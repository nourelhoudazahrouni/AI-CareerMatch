package com.careermatch.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Données du formulaire d'inscription d'un étudiant. */
public record RegisterRequest(
    @NotBlank(message = "First name is required") String firstname,
    @NotBlank(message = "Last name is required") String lastname,
    @NotBlank(message = "Email is required") @Email(message = "Email must be valid") String email,
    @NotBlank(message = "Password is required") @Size(min = 6, message = "Password must have at least 6 characters") String password,
    @NotBlank(message = "Add at least one skill") String skills
) {}
