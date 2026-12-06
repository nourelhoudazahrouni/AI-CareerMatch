package com.careermatch.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Candidature : offre visée + message de motivation (facultatif). */
public record ApplyRequest(
    @NotNull(message = "Choose an internship") Long internshipId,
    @Size(max = 1000, message = "The message must be at most 1000 characters") String message
) {}
