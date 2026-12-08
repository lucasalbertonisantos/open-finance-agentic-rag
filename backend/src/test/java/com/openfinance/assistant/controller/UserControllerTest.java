package com.openfinance.assistant.controller;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.allOf;

import java.time.LocalDate;

import com.openfinance.assistant.UserFixtures;
import com.openfinance.assistant.config.SecurityConfig;
import com.openfinance.assistant.entity.UsageKind;
import com.openfinance.assistant.entity.UserStatus;
import com.openfinance.assistant.exception.EmailDeliveryException;
import com.openfinance.assistant.exception.InvalidCredentialsException;
import com.openfinance.assistant.exception.InvalidTokenException;
import com.openfinance.assistant.exception.InvalidUserDataException;
import com.openfinance.assistant.exception.TooManyRequestsException;
import com.openfinance.assistant.exception.UsageLimitExceededException;
import com.openfinance.assistant.model.UsageOverview;
import com.openfinance.assistant.model.UsagePeriod;
import com.openfinance.assistant.service.UsageLimitService;
import com.openfinance.assistant.service.UserAccountService;
import com.openfinance.assistant.utils.JwtUtils;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Tests of {@link UserController} with the real security rules and a mocked service.
 */
@WebMvcTest(UserController.class)
@Import({ SecurityConfig.class, JwtUtils.class })
@ActiveProfiles("test")
class UserControllerTest {

	private static final String SIGNUP = """
			{"email": "ana@example.com", "name": "Ana", "birthDate": "1990-05-10"}
			""";

	private static final String TOKEN = """
			{"token": "code"}
			""";

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private UserAccountService accounts;

	@MockitoBean
	private UsageLimitService usage;

	/**
	 * Checks that the registration is public and answers 202.
	 */
	@Test
	void registersWithoutAToken() throws Exception {
		mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(SIGNUP))
			.andExpect(status().isAccepted())
			.andExpect(jsonPath("$.message").value(containsString("confirmation code")));

		verify(accounts).register("ana@example.com", "Ana", LocalDate.of(1990, 5, 10), "127.0.0.1");
	}

	/**
	 * Checks that a body that breaks the validations answers 400 with the fields.
	 */
	@Test
	void rejectsAnInvalidBody() throws Exception {
		mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"email": "not an email", "name": "Ana"}
					"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.error").value("INVALID_REQUEST"))
			.andExpect(jsonPath("$.message").value(allOf(containsString("birthDate"), containsString("email"))))
			.andExpect(jsonPath("$.document").doesNotExist());

		verify(accounts, never()).register(anyString(), anyString(), any(), anyString());
	}

	/**
	 * Checks the errors of the registration: under age, too many requests and an email that
	 * could not be sent.
	 */
	@Test
	void answersTheErrorsOfTheRegistration() throws Exception {
		doThrow(new InvalidUserDataException("You must be at least 18 years old")).when(accounts)
			.register(anyString(), anyString(), any(), anyString());
		mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(SIGNUP))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.error").value("INVALID_USER_DATA"));

		doThrow(new TooManyRequestsException("Too many requests")).when(accounts)
			.register(anyString(), anyString(), any(), anyString());
		mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(SIGNUP))
			.andExpect(status().isTooManyRequests())
			.andExpect(jsonPath("$.error").value("TOO_MANY_REQUESTS"));

		doThrow(new EmailDeliveryException("The email could not be sent; try again later", null)).when(accounts)
			.register(anyString(), anyString(), any(), anyString());
		mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(SIGNUP))
			.andExpect(status().isServiceUnavailable())
			.andExpect(jsonPath("$.error").value("EMAIL_UNAVAILABLE"));
	}

	/**
	 * Checks that the activation returns the password with the warning, and an invalid code
	 * answers 400.
	 */
	@Test
	void activatesWithTheCode() throws Exception {
		when(accounts.activate("code")).thenReturn("Generated-Password-1");
		mvc.perform(post("/api/users/activation").contentType(MediaType.APPLICATION_JSON).content(TOKEN))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.password").value("Generated-Password-1"))
			.andExpect(jsonPath("$.message").value(UserController.STORE_PASSWORD));

		when(accounts.activate("code")).thenThrow(new InvalidTokenException("The code is invalid"));
		mvc.perform(post("/api/users/activation").contentType(MediaType.APPLICATION_JSON).content(TOKEN))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.error").value("INVALID_TOKEN"));
	}

	/**
	 * Checks the public endpoints of the new password and of the deletion.
	 */
	@Test
	void confirmsThePasswordResetAndTheDeletion() throws Exception {
		mvc.perform(post("/api/users/password-reset").contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"email": "ana@example.com"}
					"""))
			.andExpect(status().isAccepted());
		verify(accounts).requestPasswordReset("ana@example.com", "127.0.0.1");

		when(accounts.confirmPasswordReset("code")).thenReturn("Generated-Password-2");
		mvc.perform(post("/api/users/password-reset/confirmation").contentType(MediaType.APPLICATION_JSON)
			.content(TOKEN)).andExpect(status().isOk()).andExpect(jsonPath("$.password").value("Generated-Password-2"));

		mvc.perform(post("/api/users/deletion/confirmation").contentType(MediaType.APPLICATION_JSON).content(TOKEN))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.message").value("The account was deleted"));
		verify(accounts).confirmDeletion("code");
	}

	/**
	 * Checks that the endpoints of the user need a token.
	 */
	@Test
	void requiresATokenForTheProfile() throws Exception {
		mvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());
		mvc.perform(post("/api/users/me/deletion")).andExpect(status().isUnauthorized());
	}

	/**
	 * Checks the profile, its change and that a successful call is counted.
	 */
	@Test
	void showsAndChangesTheProfile() throws Exception {
		when(usage.checkOther(7)).thenReturn(true);
		when(accounts.profile(7)).thenReturn(UserFixtures.user(UserStatus.ACTIVE));
		mvc.perform(get("/api/users/me").with(user7()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.email").value("ana@example.com"))
			.andExpect(jsonPath("$.birthDate").value("1990-05-10"))
			.andExpect(jsonPath("$.role").value("USER"))
			.andExpect(jsonPath("$.registeredAt").value("2026-01-15T12:00:00Z"));
		verify(usage).record(7, UsageKind.OTHER, "127.0.0.1");

		when(accounts.updateProfile(7, "Bia", null)).thenReturn(UserFixtures.user(UserStatus.ACTIVE));
		mvc.perform(patch("/api/users/me").with(user7()).contentType(MediaType.APPLICATION_JSON).content("""
				{"name": "Bia", "email": "ignored@example.com"}
				""")).andExpect(status().isOk());
		verify(accounts).updateProfile(7, "Bia", null);
	}

	/**
	 * Checks the deletion request and the usage of the period.
	 */
	@Test
	void requestsTheDeletionAndShowsTheUsage() throws Exception {
		mvc.perform(post("/api/users/me/deletion").with(user7())).andExpect(status().isAccepted());
		verify(accounts).requestDeletion(7, "127.0.0.1");

		when(usage.overview(7)).thenReturn(new UsageOverview(
				new UsagePeriod(LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1)), 4, 30, 12, 100));
		mvc.perform(get("/api/users/me/usage").with(user7()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.periodStart").value("2026-12-01"))
			.andExpect(jsonPath("$.renewsOn").value("2027-01-01"))
			.andExpect(jsonPath("$.queries").value(4))
			.andExpect(jsonPath("$.queryLimit").value(30))
			.andExpect(jsonPath("$.otherCalls").value(12))
			.andExpect(jsonPath("$.otherLimit").value(100));
	}

	/**
	 * Checks that the limit and the status of the account are checked before the call, which
	 * then is neither run nor counted.
	 */
	@Test
	void stopsTheCallWhenTheLimitIsReachedOrTheAccountIsNotActive() throws Exception {
		when(usage.checkOther(7)).thenThrow(new UsageLimitExceededException("Monthly limit reached"));
		mvc.perform(get("/api/users/me").with(user7()))
			.andExpect(status().isTooManyRequests())
			.andExpect(jsonPath("$.error").value("USAGE_LIMIT_EXCEEDED"));

		doThrow(new InvalidCredentialsException("The account is not active")).when(usage).checkOther(7);
		mvc.perform(get("/api/users/me").with(user7()))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.error").value("INVALID_CREDENTIALS"));

		verify(accounts, never()).profile(anyLong());
		verify(usage, never()).record(anyLong(), eq(UsageKind.OTHER), anyString());
	}

	/**
	 * Authenticates as user 7.
	 *
	 * @return the request processor
	 */
	private static RequestPostProcessor user7() {
		return jwt().jwt(token -> token.subject("7"));
	}

}
