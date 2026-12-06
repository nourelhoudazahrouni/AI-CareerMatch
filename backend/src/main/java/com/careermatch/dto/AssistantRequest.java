package com.careermatch.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Question posée à l'assistant d'orientation. */
public record AssistantRequest(
    @NotBlank(message = "Type a question") @Size(max = 500, message = "Keep the question under 500 characters") String message
) {}
