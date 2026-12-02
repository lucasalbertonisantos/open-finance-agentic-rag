package com.openfinance.assistant.dto;

import com.openfinance.assistant.model.AuthTokens;

/**
 * Tokens of a session.
 *
 * @param accessToken token for the {@code Authorization: Bearer} header
 * @param tokenType always {@code Bearer}
 * @param expiresIn seconds until the access token expires
 * @param refreshToken token to renew the session, valid once
 */
public record TokenResponse(String accessToken, String tokenType, long expiresIn, String refreshToken) {

	/**
	 * Creates the response from the issued tokens.
	 *
	 * @param tokens issued tokens
	 * @return the response
	 */
	public static TokenResponse of(AuthTokens tokens) {
		return new TokenResponse(tokens.accessToken(), "Bearer", tokens.accessTokenValidity().toSeconds(),
				tokens.refreshToken());
	}

}
