package com.openfinance.assistant.dto;

import com.openfinance.assistant.model.SearchMode;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * A search of passages, without asking the model.
 *
 * @param question question to search for
 * @param limit largest number of passages; the configured number when empty
 * @param mode {@code HYBRID} or {@code VECTOR}; the configured mode when empty
 */
public record SearchRequest(@NotBlank @Size(max = 2000) String question, @Min(1) @Max(50) Integer limit,
		SearchMode mode) {
}
