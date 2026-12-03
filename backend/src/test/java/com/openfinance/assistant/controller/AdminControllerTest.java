package com.openfinance.assistant.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import com.openfinance.assistant.config.SecurityConfig;
import com.openfinance.assistant.dto.ErrorResponse;
import com.openfinance.assistant.entity.ReleaseScope;
import com.openfinance.assistant.exception.ServiceLimitReachedException;
import com.openfinance.assistant.model.QueryCapacity;
import com.openfinance.assistant.model.UsagePeriod;
import com.openfinance.assistant.service.UsageLimitService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Tests of {@link AdminController} with the real security rules and a mocked service.
 */
@WebMvcTest(AdminController.class)
@Import(SecurityConfig.class)
@ActiveProfiles("test")
class AdminControllerTest {

	private static final UsagePeriod DECEMBER = new UsagePeriod(LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1));

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private UsageLimitService usage;

	/**
	 * Checks that the administration needs the administrator role.
	 */
	@Test
	void requiresTheAdministratorRole() throws Exception {
		mvc.perform(get("/api/admin/query-capacity")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/admin/query-capacity").with(jwt().jwt(token -> token.subject("7"))))
			.andExpect(status().isForbidden());
	}

	/**
	 * Checks the state of the limit of the service.
	 */
	@Test
	void showsTheLimitOfTheService() throws Exception {
		when(usage.capacity()).thenReturn(new QueryCapacity(DECEMBER, 1500, 1500, ReleaseScope.ADMIN));

		mvc.perform(get("/api/admin/query-capacity").with(admin()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.periodStart").value("2026-12-01"))
			.andExpect(jsonPath("$.renewsOn").value("2027-01-01"))
			.andExpect(jsonPath("$.used").value(1500))
			.andExpect(jsonPath("$.limit").value(1500))
			.andExpect(jsonPath("$.release").value("ADMIN"))
			.andExpect(jsonPath("$.blockedForUsers").value(true))
			.andExpect(jsonPath("$.blockedForAdmins").value(false));
	}

	/**
	 * Checks the release by the administrator of the token, and that an unknown scope answers
	 * 400.
	 */
	@Test
	void releasesTheQuestions() throws Exception {
		when(usage.release(ReleaseScope.ALL, 1)).thenReturn(new QueryCapacity(DECEMBER, 1500, 1500, ReleaseScope.ALL));

		mvc.perform(put("/api/admin/query-capacity/release").with(admin())
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"release": "ALL"}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.release").value("ALL"))
			.andExpect(jsonPath("$.blockedForUsers").value(false));

		mvc.perform(put("/api/admin/query-capacity/release").with(admin())
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"release": "SOME"}
					""")).andExpect(status().isBadRequest());
		mvc.perform(put("/api/admin/query-capacity/release").with(admin())
			.contentType(MediaType.APPLICATION_JSON)
			.content("{}")).andExpect(status().isBadRequest());
	}

	/**
	 * Checks that the limit of the service answers 503, for the API that will ask the model.
	 */
	@Test
	void answersServiceUnavailableWhenTheServiceLimitIsReached() {
		ResponseEntity<ErrorResponse> response = new ApiExceptionHandler()
			.serviceLimitReached(new ServiceLimitReachedException("The service reached its monthly limit"));

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
		assertThat(response.getBody().error()).isEqualTo("SERVICE_LIMIT_REACHED");
	}

	/**
	 * Authenticates as administrator 1.
	 *
	 * @return the request processor
	 */
	private static RequestPostProcessor admin() {
		return jwt().jwt(token -> token.subject("1")).authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
	}

}
