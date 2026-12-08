package com.openfinance.assistant.dto;

import jakarta.validation.constraints.Size;

/**
 * A refresh token sent in the body, to renew or end a session. Browsers leave it empty and send
 * the cookie instead.
 *
 * @param refreshToken the refresh token, or {@code null} to use the cookie
 */
public record RefreshRequest(@Size(max = 100) String refreshToken) {
}
