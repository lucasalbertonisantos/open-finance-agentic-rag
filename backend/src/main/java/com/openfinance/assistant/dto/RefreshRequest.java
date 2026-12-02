package com.openfinance.assistant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * A refresh token, to renew or end a session.
 *
 * @param refreshToken the refresh token
 */
public record RefreshRequest(@NotBlank @Size(max = 100) String refreshToken) {
}
