package com.openfinance.assistant.controller;

import com.openfinance.assistant.config.SecurityProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/**
 * The cookie that keeps the refresh token in browsers.
 * <ul>
 * <li>{@code HttpOnly}: no JavaScript can read it, so a script injected in the page (XSS)
 * cannot steal it.</li>
 * <li>{@code Secure}: sent only over HTTPS (browsers also accept it on {@code localhost}).</li>
 * <li>{@code SameSite=Strict}: not sent by requests started from other sites (CSRF).</li>
 * <li>{@code Path=/api/auth}: sent only to the renewal and the logout, not to every API.</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
public class RefreshTokenCookie {

	/** Name of the cookie. */
	public static final String NAME = "refresh_token";

	/** Only path that receives the cookie. */
	public static final String PATH = "/api/auth";

	private final SecurityProperties properties;

	/**
	 * Creates the cookie with a refresh token, valid as long as the token.
	 *
	 * @param refreshToken the refresh token
	 * @return the value of the {@code Set-Cookie} header
	 */
	public String create(String refreshToken) {
		return build(refreshToken).maxAge(properties.refreshTokenValidity()).build().toString();
	}

	/**
	 * Creates the header that removes the cookie from the browser.
	 *
	 * @return the value of the {@code Set-Cookie} header
	 */
	public String remove() {
		return build("").maxAge(0).build().toString();
	}

	/**
	 * Starts the cookie with its security attributes.
	 *
	 * @param value value of the cookie
	 * @return the builder, missing only the duration
	 */
	private ResponseCookie.ResponseCookieBuilder build(String value) {
		return ResponseCookie.from(NAME, value).httpOnly(true).secure(true).sameSite("Strict").path(PATH);
	}

}
