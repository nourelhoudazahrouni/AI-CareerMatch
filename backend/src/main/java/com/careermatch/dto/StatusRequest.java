package com.careermatch.dto;

import com.careermatch.model.ApplicationStatus;
import jakarta.validation.constraints.NotNull;

/** Décision du recruteur sur une candidature. */
public record StatusRequest(
    @NotNull(message = "Status is required") ApplicationStatus status
) {}
