package com.openfinance.assistant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * A code received by email.
 *
 * @param token the code
 */
public record TokenRequest(@NotBlank @Size(max = 100) String token) {
}
