package com.openfinance.assistant.model;

import java.time.Duration;

/**
 * Tokens issued at login or refresh.
 *
 * @param accessToken signed JWT sent in the {@code Authorization: Bearer} header
 * @param accessTokenValidity validity of the access token
 * @param refreshToken token to get a new access token; it can be used only once
 */
public record AuthTokens(String accessToken, Duration accessTokenValidity, String refreshToken) {
}
