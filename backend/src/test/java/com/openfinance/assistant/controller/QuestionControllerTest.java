package com.openfinance.assistant.controller;

import static com.openfinance.assistant.AnswerFixtures.CONSENT;
import static com.openfinance.assistant.AnswerFixtures.SONNET;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import com.openfinance.assistant.config.SecurityConfig;
import com.openfinance.assistant.exception.AnswerRefusedException;
import com.openfinance.assistant.exception.ModelChoiceForbiddenException;
import com.openfinance.assistant.exception.ModelUnavailableException;
import com.openfinance.assistant.exception.ServiceLimitReachedException;
import com.openfinance.assistant.exception.UnsupportedModelException;
import com.openfinance.assistant.model.Answer;
import com.openfinance.assistant.model.AnswerCitation;
import com.openfinance.assistant.model.TokenUsage;
import com.openfinance.assistant.service.QuestionService;
import com.openfinance.assistant.service.UsageLimitService;
import com.openfinance.assistant.utils.JwtUtils;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Tests of {@link QuestionController} with the real security rules and a mocked service.
 */
@WebMvcTest(QuestionController.class)
@Import({ SecurityConfig.class, JwtUtils.class })
@ActiveProfiles("test")
class QuestionControllerTest {

	private static final String QUESTION = "Qual o prazo de validade de um consentimento?";

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private QuestionService questions;

	@MockitoBean
	private UsageLimitService usage;

	/**
	 * Checks the answer: the text, the model that answered and the citations. The question is
	 * not counted by the limit of the other APIs.
	 */
	@Test
	void answersWithTheModelAndTheCitations() throws Exception {
		when(questions.ask(7, "127.0.0.1", QUESTION, null)).thenReturn(new Answer("O prazo deve ser compatível.",
				SONNET, List.of(new AnswerCitation(CONSENT, "prazo de validade")), false, new TokenUsage(1200, 300)));

		ask("""
				{"question": "Qual o prazo de validade de um consentimento?"}
				""")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.answer").value("O prazo deve ser compatível."))
			.andExpect(jsonPath("$.model").value(SONNET))
			.andExpect(jsonPath("$.truncated").value(false))
			.andExpect(jsonPath("$.citations[0].document").value("RES_CONJ_1"))
			.andExpect(jsonPath("$.citations[0].documentName").value("Resolução Conjunta nº 1/2020"))
			.andExpect(jsonPath("$.citations[0].version").value("v10"))
			.andExpect(jsonPath("$.citations[0].section").value("Art. 10"))
			.andExpect(jsonPath("$.citations[0].citedText").value("prazo de validade"))
			.andExpect(jsonPath("$.usage").doesNotExist());

		verify(usage, never()).checkOther(anyLong());
	}

	/**
	 * Checks that an administrator also sees the tokens used.
	 */
	@Test
	void showsTheTokensToAnAdministrator() throws Exception {
		when(questions.ask(1, "127.0.0.1", QUESTION, null))
			.thenReturn(new Answer("O prazo deve ser compatível.", SONNET, List.of(), false, new TokenUsage(1200, 300)));

		mvc.perform(post("/api/questions")
			.with(jwt().jwt(token -> token.subject("1").claim(SecurityConfig.ROLES_CLAIM, List.of("ADMIN"))))
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"question": "Qual o prazo de validade de um consentimento?"}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.usage.inputTokens").value(1200))
			.andExpect(jsonPath("$.usage.outputTokens").value(300));
	}

	/**
	 * Checks that the question needs a token and a text.
	 */
	@Test
	void requiresATokenAndAQuestion() throws Exception {
		mvc.perform(post("/api/questions").contentType(MediaType.APPLICATION_JSON).content("""
				{"question": "Qual o prazo?"}
				""")).andExpect(status().isUnauthorized());
		ask("""
				{"question": " "}
				""").andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("INVALID_REQUEST"));
	}

	/**
	 * Checks the errors of the questions.
	 */
	@Test
	void answersTheErrorsOfTheQuestions() throws Exception {
		String body = """
				{"question": "Qual o prazo?", "model": "claude-haiku-5-5"}
				""";
		doThrow(new ModelChoiceForbiddenException("Only administrators can choose the model")).when(questions).ask(anyLong(), anyString(), anyString(), any());
		ask(body).andExpect(status().isForbidden()).andExpect(jsonPath("$.error").value("MODEL_CHOICE_FORBIDDEN"));

		doThrow(new UnsupportedModelException("not allowed")).when(questions).ask(anyLong(), anyString(), anyString(), any());
		ask(body).andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("UNSUPPORTED_MODEL"));

		doThrow(new AnswerRefusedException("declined")).when(questions).ask(anyLong(), anyString(), anyString(), any());
		ask(body).andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.error").value("ANSWER_REFUSED"));

		doThrow(new ServiceLimitReachedException("blocked")).when(questions).ask(anyLong(), anyString(), anyString(), any());
		ask(body).andExpect(status().isServiceUnavailable())
			.andExpect(jsonPath("$.error").value("SERVICE_LIMIT_REACHED"));

		doThrow(new ModelUnavailableException("overloaded", true, null)).when(questions).ask(anyLong(), anyString(), anyString(), any());
		ask(body).andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.error").value("MODEL_UNAVAILABLE"));

		doThrow(new ModelUnavailableException("failed", false, null)).when(questions).ask(anyLong(), anyString(), anyString(), any());
		ask(body).andExpect(status().isBadGateway()).andExpect(jsonPath("$.error").value("MODEL_UNAVAILABLE"));
	}

	/**
	 * Sends a question as user 7.
	 *
	 * @param json body of the request
	 * @return the result
	 * @throws Exception if the request fails
	 */
	private ResultActions ask(String json) throws Exception {
		return mvc.perform(post("/api/questions").with(jwt().jwt(token -> token.subject("7")))
			.contentType(MediaType.APPLICATION_JSON)
			.content(json));
	}

}
