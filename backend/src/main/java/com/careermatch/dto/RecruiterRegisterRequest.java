package com.careermatch.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Inscription d'une entreprise (compte recruteur). */
public record RecruiterRegisterRequest(
    @NotBlank(message = "Company name is required") String companyName,
    @NotBlank(message = "Sector is required") String sector,
    @NotBlank(message = "Location is required") String location,
    String website,
    @NotBlank(message = "Email is required") @Email(message = "Email must be valid") String email,
    @NotBlank(message = "Password is required") @Size(min = 6, message = "Password must have at least 6 characters") String password
) {}
