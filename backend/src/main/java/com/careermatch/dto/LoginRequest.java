package com.careermatch.dto;

import jakarta.validation.constraints.NotBlank;

/** Données du formulaire de connexion. */
public record LoginRequest(
    @NotBlank(message = "Email is required") String email,
    @NotBlank(message = "Password is required") String password
) {}
