package com.openfinance.assistant.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings of the access tokens, under {@code openfinance.security}.
 *
 * @param jwtSecret secret that signs the access tokens (HMAC-SHA256), at least 32 bytes
 * @param issuer issuer written in, and required from, every access token
 * @param accessTokenValidity validity of an access token
 * @param refreshTokenValidity validity of a refresh token
 */
@ConfigurationProperties("openfinance.security")
public record SecurityProperties(String jwtSecret, String issuer, Duration accessTokenValidity,
		Duration refreshTokenValidity) {
}
