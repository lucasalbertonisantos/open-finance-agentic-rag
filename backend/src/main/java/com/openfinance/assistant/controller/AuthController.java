package com.openfinance.assistant.controller;

import com.openfinance.assistant.dto.LoginRequest;
import com.openfinance.assistant.dto.RefreshRequest;
import com.openfinance.assistant.dto.TokenResponse;
import com.openfinance.assistant.exception.InvalidCredentialsException;
import com.openfinance.assistant.model.AuthTokens;
import com.openfinance.assistant.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Login, renewal and end of sessions.
 * <p>
 * The refresh token travels in one of two ways, chosen at the login, and comes back the way it
 * went: in an {@code HttpOnly} cookie for browsers (the default), or in the body for clients
 * that are not browsers. In the cookie way it never appears in a body, so a script injected in
 * the page cannot read it; to get it in the body, the password is needed.
 */
@Tag(name = "Authentication", description = "Login and sessions")
@SecurityRequirements
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

	private final AuthService auth;

	private final RefreshTokenCookie cookie;

	/**
	 * Logs in with email and password.
	 *
	 * @param body credentials and where to answer the refresh token
	 * @return the tokens of the session
	 */
	@Operation(summary = "Log in",
			description = "Answers an access token, valid for 15 minutes, and a refresh token, valid for 7 days and "
					+ "only once. The refresh token goes in an HttpOnly cookie, or in the body when "
					+ "refreshTokenInBody is true (for scripts and other clients that are not browsers).")
	@PostMapping("/login")
	public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest body) {
		return answer(auth.login(body.email(), body.password()), body.wantsRefreshTokenInBody());
	}

	/**
	 * Renews a session; the refresh token sent stops working.
	 *
	 * @param body refresh token in the body, or empty to use the cookie
	 * @param fromCookie refresh token in the cookie
	 * @return the new tokens, the way the refresh token came
	 */
	@Operation(summary = "Renew the session",
			description = "Send the refresh token in the body, or nothing to use the cookie; the new one comes back "
					+ "the same way. The refresh token sent stops working. Using it again ends every session of the user.")
	@PostMapping("/refresh")
	public ResponseEntity<TokenResponse> refresh(@Valid @RequestBody(required = false) RefreshRequest body,
			@CookieValue(name = RefreshTokenCookie.NAME, required = false) String fromCookie) {
		String inBody = body == null ? null : body.refreshToken();
		if (StringUtils.hasText(inBody)) {
			return answer(auth.refresh(inBody), true);
		}
		if (StringUtils.hasText(fromCookie)) {
			return answer(auth.refresh(fromCookie), false);
		}
		throw new InvalidCredentialsException("Invalid refresh token");
	}

	/**
	 * Ends a session and removes the cookie.
	 *
	 * @param body refresh token in the body, or empty to use the cookie
	 * @param fromCookie refresh token in the cookie
	 * @return no content
	 */
	@Operation(summary = "End the session", description = "Send the refresh token in the body, or nothing to use the cookie.")
	@PostMapping("/logout")
	public ResponseEntity<Void> logout(@Valid @RequestBody(required = false) RefreshRequest body,
			@CookieValue(name = RefreshTokenCookie.NAME, required = false) String fromCookie) {
		String inBody = body == null ? null : body.refreshToken();
		String refreshToken = StringUtils.hasText(inBody) ? inBody : fromCookie;
		if (StringUtils.hasText(refreshToken)) {
			auth.logout(refreshToken);
		}
		return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie.remove()).build();
	}

	/**
	 * Answers the tokens, with the refresh token in the body or in the cookie.
	 *
	 * @param tokens issued tokens
	 * @param inBody whether the refresh token goes in the body
	 * @return the response
	 */
	private ResponseEntity<TokenResponse> answer(AuthTokens tokens, boolean inBody) {
		if (inBody) {
			return ResponseEntity.ok(TokenResponse.of(tokens, true));
		}
		return ResponseEntity.ok()
			.header(HttpHeaders.SET_COOKIE, cookie.create(tokens.refreshToken()))
			.body(TokenResponse.of(tokens, false));
	}

}
