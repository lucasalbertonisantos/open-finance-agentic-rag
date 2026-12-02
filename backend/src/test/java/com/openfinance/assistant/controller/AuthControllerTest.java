package com.openfinance.assistant.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;

import com.openfinance.assistant.config.SecurityConfig;
import com.openfinance.assistant.exception.InvalidCredentialsException;
import com.openfinance.assistant.model.AuthTokens;
import com.openfinance.assistant.service.AuthService;
import com.openfinance.assistant.service.UsageLimitService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Tests of {@link AuthController} with the real security rules and a mocked service.
 */
@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
@ActiveProfiles("test")
class AuthControllerTest {

	private static final String REFRESH = """
			{"refreshToken": "refresh-1"}
			""";

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private AuthService auth;

	@MockitoBean
	private UsageLimitService usage;

	/**
	 * Checks that the login is public and returns the tokens.
	 */
	@Test
	void logsIn() throws Exception {
		when(auth.login("ana@example.com", "secret"))
			.thenReturn(new AuthTokens("access", Duration.ofMinutes(15), "refresh-1"));

		mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
				{"email": "ana@example.com", "password": "secret"}
				"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.accessToken").value("access"))
			.andExpect(jsonPath("$.tokenType").value("Bearer"))
			.andExpect(jsonPath("$.expiresIn").value(900))
			.andExpect(jsonPath("$.refreshToken").value("refresh-1"));
	}

	/**
	 * Checks that wrong credentials answer 401 and an empty password 400.
	 */
	@Test
	void rejectsWrongCredentials() throws Exception {
		when(auth.login("ana@example.com", "wrong"))
			.thenThrow(new InvalidCredentialsException("Invalid email or password"));

		mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
				{"email": "ana@example.com", "password": "wrong"}
				"""))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.message").value("Invalid email or password"));
		mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
				{"email": "ana@example.com", "password": ""}
				""")).andExpect(status().isBadRequest());
	}

	/**
	 * Checks the renewal and the end of a session.
	 */
	@Test
	void refreshesAndLogsOut() throws Exception {
		when(auth.refresh("refresh-1")).thenReturn(new AuthTokens("access-2", Duration.ofMinutes(15), "refresh-2"));

		mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON).content(REFRESH))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.refreshToken").value("refresh-2"));
		mvc.perform(post("/api/auth/logout").contentType(MediaType.APPLICATION_JSON).content(REFRESH))
			.andExpect(status().isNoContent());

		verify(auth).logout("refresh-1");
	}

}
