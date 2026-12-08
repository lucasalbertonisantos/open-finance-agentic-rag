package com.openfinance.assistant.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;

import com.openfinance.assistant.config.SecurityConfig;
import com.openfinance.assistant.exception.InvalidCredentialsException;
import com.openfinance.assistant.model.AuthTokens;
import com.openfinance.assistant.service.AuthService;
import com.openfinance.assistant.service.UsageLimitService;
import com.openfinance.assistant.utils.JwtUtils;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Tests of {@link AuthController} with the real security rules and a mocked service.
 */
@WebMvcTest(AuthController.class)
@Import({ SecurityConfig.class, RefreshTokenCookie.class, JwtUtils.class })
@ActiveProfiles("test")
class AuthControllerTest {

	private static final String LOGIN = """
			{"email": "ana@example.com", "password": "secret"}
			""";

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
	 * Checks that, by default, the login answers the access token in the body and the refresh
	 * token only in a protected cookie, never in the body.
	 */
	@Test
	void logsInWithTheRefreshTokenInACookie() throws Exception {
		when(auth.login("ana@example.com", "secret")).thenReturn(tokens("access", "refresh-1"));

		MvcResult result = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.accessToken").value("access"))
			.andExpect(jsonPath("$.tokenType").value("Bearer"))
			.andExpect(jsonPath("$.expiresIn").value(900))
			.andExpect(jsonPath("$.refreshToken").doesNotExist())
			.andReturn();

		assertThat(result.getResponse().getHeader(HttpHeaders.SET_COOKIE)).startsWith("refresh_token=refresh-1;")
			.contains("Path=/api/auth", "Max-Age=604800", "Secure", "HttpOnly", "SameSite=Strict");
		assertThat(result.getResponse().getContentAsString()).doesNotContain("refresh-1");
	}

	/**
	 * Checks that a client that is not a browser can ask for the refresh token in the body, and
	 * then gets no cookie.
	 */
	@Test
	void logsInWithTheRefreshTokenInTheBodyWhenAsked() throws Exception {
		when(auth.login("ana@example.com", "secret")).thenReturn(tokens("access", "refresh-1"));

		mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
				{"email": "ana@example.com", "password": "secret", "refreshTokenInBody": true}
				"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.refreshToken").value("refresh-1"))
			.andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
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
			.andExpect(jsonPath("$.message").value("Invalid email or password"))
			.andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
		mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
				{"email": "ana@example.com", "password": ""}
				""")).andExpect(status().isBadRequest());
	}

	/**
	 * Checks that a refresh token sent in the body comes back in the body, without a cookie.
	 */
	@Test
	void refreshesInTheBody() throws Exception {
		when(auth.refresh("refresh-1")).thenReturn(tokens("access-2", "refresh-2"));

		mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON).content(REFRESH))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.accessToken").value("access-2"))
			.andExpect(jsonPath("$.refreshToken").value("refresh-2"))
			.andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
	}

	/**
	 * Checks that a refresh token sent in the cookie comes back in the cookie, never in the body,
	 * with or without an empty body.
	 */
	@Test
	void refreshesWithTheCookie() throws Exception {
		when(auth.refresh("refresh-1")).thenReturn(tokens("access-2", "refresh-2"));

		for (String body : new String[] { null, "{}", "{\"refreshToken\": \" \"}" }) {
			var request = post("/api/auth/refresh").cookie(new Cookie(RefreshTokenCookie.NAME, "refresh-1"));
			if (body != null) {
				request.contentType(MediaType.APPLICATION_JSON).content(body);
			}
			MvcResult result = mvc.perform(request)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").value("access-2"))
				.andExpect(jsonPath("$.refreshToken").doesNotExist())
				.andReturn();
			assertThat(result.getResponse().getHeader(HttpHeaders.SET_COOKIE)).startsWith("refresh_token=refresh-2;")
				.contains("HttpOnly");
		}
	}

	/**
	 * Checks that, with both, the body wins and the answer goes in the body.
	 */
	@Test
	void prefersTheBodyWhenBothAreSent() throws Exception {
		when(auth.refresh("refresh-1")).thenReturn(tokens("access-2", "refresh-2"));

		mvc.perform(post("/api/auth/refresh").cookie(new Cookie(RefreshTokenCookie.NAME, "from-cookie"))
			.contentType(MediaType.APPLICATION_JSON)
			.content(REFRESH))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.refreshToken").value("refresh-2"))
			.andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));

		verify(auth, never()).refresh("from-cookie");
	}

	/**
	 * Checks that a renewal without a refresh token answers 401.
	 */
	@Test
	void rejectsARenewalWithoutRefreshToken() throws Exception {
		mvc.perform(post("/api/auth/refresh"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.error").value("INVALID_CREDENTIALS"));

		verify(auth, never()).refresh(anyString());
	}

	/**
	 * Checks that the logout ends the session sent in the body or in the cookie, and always
	 * removes the cookie.
	 */
	@Test
	void logsOutAndRemovesTheCookie() throws Exception {
		mvc.perform(post("/api/auth/logout").contentType(MediaType.APPLICATION_JSON).content(REFRESH))
			.andExpect(status().isNoContent());
		verify(auth).logout("refresh-1");

		MvcResult result = mvc.perform(post("/api/auth/logout").cookie(new Cookie(RefreshTokenCookie.NAME, "refresh-2")))
			.andExpect(status().isNoContent())
			.andReturn();
		verify(auth).logout("refresh-2");
		assertThat(result.getResponse().getHeader(HttpHeaders.SET_COOKIE)).startsWith("refresh_token=;")
			.contains("Max-Age=0", "Path=/api/auth");

		mvc.perform(post("/api/auth/logout")).andExpect(status().isNoContent());
		verify(auth, never()).logout("");
	}

	private static AuthTokens tokens(String access, String refresh) {
		return new AuthTokens(access, Duration.ofMinutes(15), refresh);
	}

}
