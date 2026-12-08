package com.openfinance.assistant.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.openfinance.assistant.model.AuthTokens;

/**
 * Tokens of a session.
 *
 * @param accessToken token for the {@code Authorization: Bearer} header
 * @param tokenType always {@code Bearer}
 * @param expiresIn seconds until the access token expires
 * @param refreshToken token to renew the session, valid once; absent when it went in the cookie
 */
public record TokenResponse(String accessToken, String tokenType, long expiresIn,
		@JsonInclude(JsonInclude.Include.NON_NULL) String refreshToken) {

	/**
	 * Creates the response from the issued tokens.
	 *
	 * @param tokens issued tokens
	 * @param withRefreshToken whether the refresh token goes in the body
	 * @return the response
	 */
	public static TokenResponse of(AuthTokens tokens, boolean withRefreshToken) {
		return new TokenResponse(tokens.accessToken(), "Bearer", tokens.accessTokenValidity().toSeconds(),
				withRefreshToken ? tokens.refreshToken() : null);
	}

}
