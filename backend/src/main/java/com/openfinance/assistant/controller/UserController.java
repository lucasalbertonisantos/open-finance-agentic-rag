package com.openfinance.assistant.controller;

import com.openfinance.assistant.dto.EmailRequest;
import com.openfinance.assistant.dto.MessageResponse;
import com.openfinance.assistant.dto.PasswordResponse;
import com.openfinance.assistant.dto.SignupRequest;
import com.openfinance.assistant.dto.TokenRequest;
import com.openfinance.assistant.dto.UpdateProfileRequest;
import com.openfinance.assistant.dto.UsageResponse;
import com.openfinance.assistant.dto.UserResponse;
import com.openfinance.assistant.service.UsageLimitService;
import com.openfinance.assistant.service.UserAccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * User accounts. Registration and the confirmations by code are public; the endpoints under
 * {@code /me} act on the user of the access token.
 */
@Tag(name = "Users", description = "Registration, confirmations by code, profile and usage")
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

	/** Warning sent with every generated password. */
	static final String STORE_PASSWORD = "Store this password safely: it is shown only once and cannot be recovered";

	private final UserAccountService accounts;

	private final UsageLimitService usage;

	/**
	 * Registers a user and sends the confirmation code. The answer is the same whether the
	 * email is new or not.
	 *
	 * @param body registration data
	 * @param request current request, for the IP
	 * @return a message
	 */
	@Operation(summary = "Register", description = "Sends a confirmation code, valid for 30 minutes, with the usage rules. "
			+ "The answer is the same for new, pending and active emails. The user must be 18 or older.")
	@SecurityRequirements
	@PostMapping
	@ResponseStatus(HttpStatus.ACCEPTED)
	public MessageResponse register(@Valid @RequestBody SignupRequest body, HttpServletRequest request) {
		accounts.register(body.email(), body.name(), body.birthDate(), request.getRemoteAddr());
		return new MessageResponse("If the registration can proceed, a confirmation code was sent to the email");
	}

	/**
	 * Confirms a registration.
	 *
	 * @param body code received by email
	 * @return the generated password
	 */
	@Operation(summary = "Confirm the registration", description = "Answers the generated password, shown only once.")
	@SecurityRequirements
	@PostMapping("/activation")
	public PasswordResponse activate(@Valid @RequestBody TokenRequest body) {
		return new PasswordResponse(accounts.activate(body.token()), STORE_PASSWORD);
	}

	/**
	 * Asks for a new password. The answer is the same whether the email exists or not.
	 *
	 * @param body email of the user
	 * @param request current request, for the IP
	 * @return a message
	 */
	@Operation(summary = "Ask for a new password", description = "Sends a confirmation code if the email belongs to an "
			+ "active account. The current password works until the code is confirmed.")
	@SecurityRequirements
	@PostMapping("/password-reset")
	@ResponseStatus(HttpStatus.ACCEPTED)
	public MessageResponse requestPasswordReset(@Valid @RequestBody EmailRequest body, HttpServletRequest request) {
		accounts.requestPasswordReset(body.email(), request.getRemoteAddr());
		return new MessageResponse("If the email belongs to an active account, a confirmation code was sent to it");
	}

	/**
	 * Confirms a new password.
	 *
	 * @param body code received by email
	 * @return the generated password
	 */
	@Operation(summary = "Confirm the new password", description = "Answers the generated password, shown only once, "
			+ "and ends every session.")
	@SecurityRequirements
	@PostMapping("/password-reset/confirmation")
	public PasswordResponse confirmPasswordReset(@Valid @RequestBody TokenRequest body) {
		return new PasswordResponse(accounts.confirmPasswordReset(body.token()), STORE_PASSWORD);
	}

	/**
	 * Confirms the deletion of an account.
	 *
	 * @param body code received by email
	 * @return a message
	 */
	@Operation(summary = "Confirm the deletion", description = "The account is kept for 30 days; registering again in "
			+ "this time restores it.")
	@SecurityRequirements
	@PostMapping("/deletion/confirmation")
	public MessageResponse confirmDeletion(@Valid @RequestBody TokenRequest body) {
		accounts.confirmDeletion(body.token());
		return new MessageResponse("The account was deleted");
	}

	/**
	 * Shows the profile of the user.
	 *
	 * @param jwt access token
	 * @return the profile
	 */
	@Operation(summary = "Show the profile")
	@GetMapping("/me")
	public UserResponse profile(@AuthenticationPrincipal Jwt jwt) {
		return UserResponse.of(accounts.profile(userId(jwt)));
	}

	/**
	 * Changes the name or the date of birth of the user.
	 *
	 * @param jwt access token
	 * @param body new values
	 * @return the changed profile
	 */
	@Operation(summary = "Change the profile", description = "Changes the name or the date of birth; empty fields are "
			+ "kept. The email cannot be changed.")
	@PatchMapping("/me")
	public UserResponse updateProfile(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateProfileRequest body) {
		return UserResponse.of(accounts.updateProfile(userId(jwt), body.name(), body.birthDate()));
	}

	/**
	 * Asks for the deletion of the account; a confirmation code is sent by email.
	 *
	 * @param jwt access token
	 * @param request current request, for the IP
	 * @return a message
	 */
	@Operation(summary = "Ask for the deletion", description = "Sends a confirmation code by email.")
	@PostMapping("/me/deletion")
	@ResponseStatus(HttpStatus.ACCEPTED)
	public MessageResponse requestDeletion(@AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
		accounts.requestDeletion(userId(jwt), request.getRemoteAddr());
		return new MessageResponse("A confirmation code was sent to the email");
	}

	/**
	 * Shows the usage of the current period.
	 *
	 * @param jwt access token
	 * @return the usage and the limits
	 */
	@Operation(summary = "Show the usage", description = "Calls of the current period and the monthly limits.")
	@GetMapping("/me/usage")
	public UsageResponse usage(@AuthenticationPrincipal Jwt jwt) {
		return UsageResponse.of(usage.overview(userId(jwt)));
	}

	/**
	 * Reads the id of the user from the access token.
	 *
	 * @param jwt access token
	 * @return the id of the user
	 */
	private static long userId(Jwt jwt) {
		return Long.parseLong(jwt.getSubject());
	}

}
