package com.openfinance.assistant.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.openfinance.assistant.TestcontainersConfiguration;
import com.openfinance.assistant.entity.AppUser;
import com.openfinance.assistant.service.UserEmailService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * End-to-end tests of the accounts through the API, with the real security and PostgreSQL.
 * The emails are captured to read the codes. Each test uses its own emails, because the
 * requests commit.
 */
@Tag("integration")
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserAccountFlowTests {

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private UserEmailService emails;

	/**
	 * Goes through registration, login, profile, refresh, deletion and registration again.
	 */
	@Test
	void runsTheWholeLifeOfAnAccount() throws Exception {
		register("Flow@Example.com", "Ana").andExpect(status().isAccepted());
		String password = activate(lastActivationCode("flow@example.com"));

		String[] session = login("flow@example.com", password);
		String registeredAt = JsonPath.read(me(session[0]).andExpect(status().isOk())
			.andExpect(jsonPath("$.email").value("flow@example.com"))
			.andExpect(jsonPath("$.role").value("USER"))
			.andReturn()
			.getResponse()
			.getContentAsString(), "$.registeredAt");

		mvc.perform(get("/api/users/me/usage").header(HttpHeaders.AUTHORIZATION, "Bearer " + session[0]))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.otherCalls").value(1))
			.andExpect(jsonPath("$.otherLimit").value(100));
		mvc.perform(get("/api/documents").header(HttpHeaders.AUTHORIZATION, "Bearer " + session[0]))
			.andExpect(status().isForbidden());

		mvc.perform(patch("/api/users/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + session[0])
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"name": "Ana Maria", "birthDate": "2015-01-01"}
					""")).andExpect(status().isBadRequest());

		String[] renewed = refresh(session[1]);
		refreshRequest(session[1]).andExpect(status().isUnauthorized());
		refreshRequest(renewed[1]).andExpect(status().isUnauthorized());

		mvc.perform(post("/api/users/me/deletion").header(HttpHeaders.AUTHORIZATION, "Bearer " + renewed[0]))
			.andExpect(status().isAccepted());
		ArgumentCaptor<String> deletionCode = ArgumentCaptor.forClass(String.class);
		verify(emails).sendDeletionConfirmation(argThat(user -> user.getEmail().equals("flow@example.com")),
				deletionCode.capture());
		postJson("/api/users/deletion/confirmation", "{\"token\": \"" + deletionCode.getValue() + "\"}")
			.andExpect(status().isOk());

		me(renewed[0]).andExpect(status().isUnauthorized());
		loginRequest("flow@example.com", password).andExpect(status().isUnauthorized());

		register("flow@example.com", "Ana Souza").andExpect(status().isAccepted());
		String newPassword = activate(lastActivationCode("flow@example.com"));
		me(login("flow@example.com", newPassword)[0]).andExpect(status().isOk())
			.andExpect(jsonPath("$.name").value("Ana Souza"))
			.andExpect(jsonPath("$.registeredAt").value(registeredAt));
	}

	/**
	 * Checks that the current password works until the new one is confirmed, and that a code
	 * works only once.
	 */
	@Test
	void keepsThePasswordUntilTheNewOneIsConfirmed() throws Exception {
		register("reset@example.com", "Bia").andExpect(status().isAccepted());
		String activationCode = lastActivationCode("reset@example.com");
		String password = activate(activationCode);
		postJson("/api/users/activation", "{\"token\": \"" + activationCode + "\"}")
			.andExpect(status().isBadRequest());

		postJson("/api/users/password-reset", "{\"email\": \"reset@example.com\"}").andExpect(status().isAccepted());
		postJson("/api/users/password-reset", "{\"email\": \"nobody@example.com\"}").andExpect(status().isAccepted());
		ArgumentCaptor<String> resetCode = ArgumentCaptor.forClass(String.class);
		verify(emails).sendPasswordReset(argThat(user -> user.getEmail().equals("reset@example.com")),
				resetCode.capture());
		String[] session = login("reset@example.com", password);

		String newPassword = JsonPath.read(postJson("/api/users/password-reset/confirmation",
				"{\"token\": \"" + resetCode.getValue() + "\"}")
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString(), "$.password");

		loginRequest("reset@example.com", password).andExpect(status().isUnauthorized());
		login("reset@example.com", newPassword);
		refreshRequest(session[1]).andExpect(status().isUnauthorized());
	}

	/**
	 * Checks that the configured email becomes administrator and can manage the documents.
	 */
	@Test
	void letsTheAdministratorManageTheDocuments() throws Exception {
		register("admin@example.com", "Admin").andExpect(status().isAccepted());
		String[] session = login("admin@example.com", activate(lastActivationCode("admin@example.com")));

		mvc.perform(get("/api/documents").header(HttpHeaders.AUTHORIZATION, "Bearer " + session[0]))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(10));
	}

	/**
	 * Sends a registration.
	 *
	 * @param email email
	 * @param name name
	 * @return the result
	 * @throws Exception if the request fails
	 */
	private ResultActions register(String email, String name) throws Exception {
		return postJson("/api/users", "{\"email\": \"" + email + "\", \"name\": \"" + name
				+ "\", \"birthDate\": \"1990-05-10\"}");
	}

	/**
	 * Gets the last activation code sent to an email.
	 *
	 * @param email email
	 * @return the code
	 */
	private String lastActivationCode(String email) {
		ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
		verify(emails, Mockito.atLeastOnce()).sendActivation(argThat(user -> user.getEmail().equals(email)),
				code.capture(), any());
		return code.getValue();
	}

	/**
	 * Activates an account.
	 *
	 * @param code activation code
	 * @return the generated password
	 * @throws Exception if the request fails
	 */
	private String activate(String code) throws Exception {
		return JsonPath.read(postJson("/api/users/activation", "{\"token\": \"" + code + "\"}")
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString(), "$.password");
	}

	/**
	 * Logs in.
	 *
	 * @param email email
	 * @param password password
	 * @return the access token and the refresh token
	 * @throws Exception if the request fails
	 */
	private String[] login(String email, String password) throws Exception {
		return tokens(loginRequest(email, password).andExpect(status().isOk()));
	}

	/**
	 * Sends a login.
	 *
	 * @param email email
	 * @param password password
	 * @return the result
	 * @throws Exception if the request fails
	 */
	private ResultActions loginRequest(String email, String password) throws Exception {
		return postJson("/api/auth/login", "{\"email\": \"" + email + "\", \"password\": \"" + password + "\"}");
	}

	/**
	 * Renews a session.
	 *
	 * @param refreshToken refresh token
	 * @return the new access token and refresh token
	 * @throws Exception if the request fails
	 */
	private String[] refresh(String refreshToken) throws Exception {
		return tokens(refreshRequest(refreshToken).andExpect(status().isOk()));
	}

	/**
	 * Sends a renewal.
	 *
	 * @param refreshToken refresh token
	 * @return the result
	 * @throws Exception if the request fails
	 */
	private ResultActions refreshRequest(String refreshToken) throws Exception {
		return postJson("/api/auth/refresh", "{\"refreshToken\": \"" + refreshToken + "\"}");
	}

	/**
	 * Reads the tokens of a response.
	 *
	 * @param result response with tokens
	 * @return the access token and the refresh token
	 * @throws Exception if the body cannot be read
	 */
	private static String[] tokens(ResultActions result) throws Exception {
		String body = result.andReturn().getResponse().getContentAsString();
		return new String[] { JsonPath.read(body, "$.accessToken"), JsonPath.read(body, "$.refreshToken") };
	}

	/**
	 * Asks for the profile.
	 *
	 * @param accessToken access token
	 * @return the result
	 * @throws Exception if the request fails
	 */
	private ResultActions me(String accessToken) throws Exception {
		return mvc.perform(get("/api/users/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken));
	}

	/**
	 * Sends a JSON body with POST.
	 *
	 * @param path path
	 * @param json body
	 * @return the result
	 * @throws Exception if the request fails
	 */
	private ResultActions postJson(String path, String json) throws Exception {
		return mvc.perform(post(path)
			.contentType(MediaType.APPLICATION_JSON)
			.content(json));
	}

}
