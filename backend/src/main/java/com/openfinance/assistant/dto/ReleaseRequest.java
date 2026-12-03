package com.openfinance.assistant.dto;

import com.openfinance.assistant.entity.ReleaseScope;
import jakarta.validation.constraints.NotNull;

/**
 * Who can ask the model after the monthly limit of the service, until the end of the month.
 *
 * @param release {@code NONE}, {@code ADMIN} or {@code ALL}
 */
public record ReleaseRequest(@NotNull ReleaseScope release) {
}
