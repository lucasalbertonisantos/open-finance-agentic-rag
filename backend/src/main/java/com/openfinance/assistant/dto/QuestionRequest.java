package com.openfinance.assistant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * A question to the assistant.
 *
 * @param question the question
 * @param model model to use; only administrators can choose it
 */
public record QuestionRequest(@NotBlank @Size(max = 2000) String question, @Size(max = 100) String model) {
}
