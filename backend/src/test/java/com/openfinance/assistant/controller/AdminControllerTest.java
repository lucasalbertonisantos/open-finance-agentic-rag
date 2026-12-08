package com.openfinance.assistant.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

import com.openfinance.assistant.config.SecurityConfig;
import com.openfinance.assistant.dto.ErrorResponse;
import com.openfinance.assistant.entity.ReleaseScope;
import com.openfinance.assistant.exception.ServiceLimitReachedException;
import com.openfinance.assistant.model.Passage;
import com.openfinance.assistant.model.QueryCapacity;
import com.openfinance.assistant.model.ScoredPassage;
import com.openfinance.assistant.model.SearchMode;
import com.openfinance.assistant.model.SearchTuning;
import com.openfinance.assistant.model.SearchResult;
import com.openfinance.assistant.model.UsagePeriod;
import com.openfinance.assistant.service.PassageSearchService;
import com.openfinance.assistant.service.UsageLimitService;
import com.openfinance.assistant.utils.JwtUtils;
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
@Import({ SecurityConfig.class, JwtUtils.class })
@ActiveProfiles("test")
class AdminControllerTest {

	private static final UsagePeriod DECEMBER = new UsagePeriod(LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1));

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private UsageLimitService usage;

	@MockitoBean
	private PassageSearchService search;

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
	 * Checks the search of passages: the configured number by default, or the chosen one, with
	 * the similarity of each passage.
	 */
	@Test
	void searchesPassagesWithoutAskingTheModel() throws Exception {
		Passage consent = new Passage("RES_CONJ_1", "Resolução Conjunta nº 1/2020", "v10", "Art. 10",
				"O consentimento deve ter prazo de validade.");
		when(search.search("Qual o prazo?", null, null, SearchTuning.NONE))
			.thenReturn(new SearchResult(List.of(new ScoredPassage(consent, 0.875, 3, 1))));
		when(search.search("Qual o prazo?", 20, SearchMode.VECTOR, SearchTuning.NONE))
			.thenReturn(new SearchResult(List.of()));
		when(search.search("Qual o prazo?", null, SearchMode.HYBRID, new SearchTuning(0.3, 0.05, 2)))
			.thenReturn(new SearchResult(List.of()));

		mvc.perform(post("/api/admin/search").with(admin())
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"question": "Qual o prazo?"}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].document").value("RES_CONJ_1"))
			.andExpect(jsonPath("$[0].documentName").value("Resolução Conjunta nº 1/2020"))
			.andExpect(jsonPath("$[0].version").value("v10"))
			.andExpect(jsonPath("$[0].section").value("Art. 10"))
			.andExpect(jsonPath("$[0].similarity").value(0.875))
			.andExpect(jsonPath("$[0].vectorRank").value(3))
			.andExpect(jsonPath("$[0].keywordRank").value(1))
			.andExpect(jsonPath("$[0].text").value("O consentimento deve ter prazo de validade."));
		mvc.perform(post("/api/admin/search").with(admin())
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"question": "Qual o prazo?", "limit": 20, "mode": "VECTOR"}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$").isEmpty());
		mvc.perform(post("/api/admin/search").with(admin())
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"question": "Qual o prazo?", "mode": "HYBRID", "keywordWeight": 0.3, "maxTermFrequency": 0.05,
					 "keywordNormalization": 2}
					"""))
			.andExpect(status().isOk());
	}

	/**
	 * Checks that the search needs the administrator role, a question and a valid number of
	 * passages.
	 */
	@Test
	void validatesTheSearch() throws Exception {
		mvc.perform(post("/api/admin/search").with(jwt().jwt(token -> token.subject("7")))
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"question": "Qual o prazo?"}
					""")).andExpect(status().isForbidden());
		mvc.perform(post("/api/admin/search").with(admin())
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"question": " "}
					""")).andExpect(status().isBadRequest());
		mvc.perform(post("/api/admin/search").with(admin())
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"question": "Qual o prazo?", "limit": 51}
					""")).andExpect(status().isBadRequest());
		mvc.perform(post("/api/admin/search").with(admin())
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"question": "Qual o prazo?", "mode": "KEYWORDS"}
					""")).andExpect(status().isBadRequest());
		for (String invalid : new String[] { "\"keywordWeight\": 3", "\"maxTermFrequency\": 0",
				"\"maxTermFrequency\": 1.5", "\"keywordNormalization\": 4" }) {
			mvc.perform(post("/api/admin/search").with(admin())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"question\": \"Qual o prazo?\", " + invalid + "}")).andExpect(status().isBadRequest());
		}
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
