package com.openfinance.assistant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Login with email and password.
 *
 * @param email email of the user
 * @param password password
 * @param refreshTokenInBody whether to answer the refresh token in the body, for clients that are
 *        not browsers (scripts, MCP, agents); by default it goes only in an {@code HttpOnly}
 *        cookie, which no JavaScript can read
 */
public record LoginRequest(@NotBlank @Size(max = 254) String email, @NotBlank @Size(max = 200) String password,
		Boolean refreshTokenInBody) {

	/**
	 * Tells whether the refresh token goes in the body instead of the cookie.
	 *
	 * @return {@code true} only when asked
	 */
	public boolean wantsRefreshTokenInBody() {
		return Boolean.TRUE.equals(refreshTokenInBody);
	}

}
