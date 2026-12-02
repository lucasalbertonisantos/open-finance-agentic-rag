package com.openfinance.assistant.controller;

import com.openfinance.assistant.dto.LoginRequest;
import com.openfinance.assistant.dto.RefreshRequest;
import com.openfinance.assistant.dto.TokenResponse;
import com.openfinance.assistant.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Login, renewal and end of sessions.
 */
@Tag(name = "Authentication", description = "Login and sessions")
@SecurityRequirements
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

	private final AuthService auth;

	/**
	 * Logs in with email and password.
	 *
	 * @param body credentials
	 * @return the tokens of the session
	 */
	@Operation(summary = "Log in", description = "Answers an access token, valid for 15 minutes, and a refresh token, "
			+ "valid for 7 days and only once.")
	@PostMapping("/login")
	public TokenResponse login(@Valid @RequestBody LoginRequest body) {
		return TokenResponse.of(auth.login(body.email(), body.password()));
	}

	/**
	 * Renews a session; the refresh token sent stops working.
	 *
	 * @param body refresh token
	 * @return the new tokens
	 */
	@Operation(summary = "Renew the session", description = "The refresh token sent stops working. Using it again "
			+ "ends every session of the user.")
	@PostMapping("/refresh")
	public TokenResponse refresh(@Valid @RequestBody RefreshRequest body) {
		return TokenResponse.of(auth.refresh(body.refreshToken()));
	}

	/**
	 * Ends a session.
	 *
	 * @param body refresh token of the session
	 */
	@Operation(summary = "End the session")
	@PostMapping("/logout")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void logout(@Valid @RequestBody RefreshRequest body) {
		auth.logout(body.refreshToken());
	}

}
