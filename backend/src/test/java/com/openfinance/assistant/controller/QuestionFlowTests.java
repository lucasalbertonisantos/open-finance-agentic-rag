package com.openfinance.assistant.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.jayway.jsonpath.JsonPath;
import com.openfinance.assistant.TestcontainersConfiguration;
import com.openfinance.assistant.entity.AppUser;
import com.openfinance.assistant.entity.Document;
import com.openfinance.assistant.entity.DocumentChunk;
import com.openfinance.assistant.entity.DocumentStatus;
import com.openfinance.assistant.entity.UserRole;
import com.openfinance.assistant.entity.UserStatus;
import com.openfinance.assistant.repository.AppUserRepository;
import com.openfinance.assistant.repository.DocumentChunkRepository;
import com.openfinance.assistant.repository.DocumentRepository;
import com.openfinance.assistant.service.EmbeddingService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.ai.anthropic.Citation;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.metadata.ChatGenerationMetadata;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * End-to-end tests of the questions through the API, with the real security, PostgreSQL with
 * pgvector and Spring AI. The model of Spring AI and the embeddings are mocked: no call reaches
 * the Anthropic API. Each test removes what it created, because the requests commit.
 */
@Tag("integration")
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class QuestionFlowTests {

	private static final String PASSWORD = "Secret-Password-1";

	private static final String QUESTION = "{\"question\": \"Qual o prazo de validade de um consentimento?\"}";

	private static final float[] EMBEDDING = embedding();

	@Autowired
	private MockMvc mvc;

	@Autowired
	private AppUserRepository users;

	@Autowired
	private DocumentRepository documents;

	@Autowired
	private DocumentChunkRepository chunks;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private JdbcTemplate jdbc;

	@MockitoBean
	private ChatModel chatModel;

	@MockitoBean
	private EmbeddingService embeddings;

	/**
	 * Makes the model answer with the model it was asked for, citing the first passage, and
	 * gives every question the same embedding.
	 */
	@BeforeEach
	void mockTheModel() {
		when(embeddings.embedQuery(anyString())).thenReturn(EMBEDDING);
		when(chatModel.call(any(Prompt.class))).thenAnswer(call -> {
			Prompt prompt = call.getArgument(0);
			return new ChatResponse(
					List.of(new Generation(new AssistantMessage("O prazo deve ser compatível com as finalidades."),
							ChatGenerationMetadata.builder().finishReason("end_turn").build())),
					ChatResponseMetadata.builder()
						.model(prompt.getOptions().getModel())
						.keyValue("citations",
								List.of(Citation.ofCharLocation("prazo de validade", 0, "Resolução", 17, 34)))
						.build());
		});
	}

	/**
	 * Removes the users, the usage and the passages created, and puts the document back.
	 */
	@AfterEach
	void cleanUp() {
		jdbc.update("DELETE FROM document_chunk");
		jdbc.update("DELETE FROM app_user");
		jdbc.update("UPDATE document SET status = 'PLANNED' WHERE code = 'RES_CONJ_1'");
	}

	/**
	 * Checks the tiers of the month: the first question goes to Opus, the next five to Sonnet
	 * and the seventh to Haiku. Each answer tells the model and cites the passage, and each
	 * question is recorded with its model and the similarity of the closest passage, not as a
	 * call to the other APIs.
	 */
	@Test
	void followsTheTiersAndRecordsTheModel() throws Exception {
		activatePassage();
		String token = login(user("ana@example.com", UserRole.USER));

		List<String> models = new ArrayList<>();
		for (int i = 0; i < 7; i++) {
			String body = ask(token, QUESTION).andExpect(status().isOk())
				.andExpect(jsonPath("$.answer").value("O prazo deve ser compatível com as finalidades."))
				.andExpect(jsonPath("$.citations[0].document").value("RES_CONJ_1"))
				.andExpect(jsonPath("$.citations[0].section").value("Art. 10"))
				.andExpect(jsonPath("$.citations[0].citedText").value("prazo de validade"))
				.andReturn()
				.getResponse()
				.getContentAsString();
			models.add(JsonPath.read(body, "$.model"));
		}

		assertThat(models).containsExactly("claude-opus-5-5", "claude-sonnet-5-5", "claude-sonnet-5-5",
				"claude-sonnet-5-5", "claude-sonnet-5-5", "claude-sonnet-5-5", "claude-haiku-5-5");
		assertThat(jdbc.queryForList("SELECT model FROM api_usage WHERE kind = 'QUERY' ORDER BY id", String.class))
			.isEqualTo(models);
		assertThat(jdbc.queryForObject("SELECT count(*) FROM api_usage WHERE kind = 'OTHER'", Long.class)).isZero();
		assertThat(jdbc.queryForList("SELECT best_similarity FROM api_usage WHERE kind = 'QUERY'", Double.class))
			.hasSize(7)
			.allSatisfy(similarity -> assertThat(similarity).isCloseTo(1.0, within(1e-6)));
	}

	/**
	 * Checks that an administrator chooses the model without using the tiers, gets the cheapest
	 * without a choice, and that a user cannot choose it.
	 */
	@Test
	void letsOnlyAdministratorsChooseTheModel() throws Exception {
		activatePassage();
		String admin = login(user("admin@example.com", UserRole.ADMIN));
		String user = login(user("bia@example.com", UserRole.USER));
		String withModel = "{\"question\": \"Qual o prazo?\", \"model\": \"claude-haiku-5-5\"}";

		ask(admin, "{\"question\": \"Qual o prazo?\", \"model\": \"claude-sonnet-5-5\"}").andExpect(status().isOk())
			.andExpect(jsonPath("$.model").value("claude-sonnet-5-5"));
		ask(admin, QUESTION).andExpect(status().isOk()).andExpect(jsonPath("$.model").value("claude-haiku-5-5"));
		ask(admin, "{\"question\": \"Qual o prazo?\", \"model\": \"gpt-5\"}").andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.error").value("UNSUPPORTED_MODEL"));
		ask(user, withModel).andExpect(status().isForbidden())
			.andExpect(jsonPath("$.error").value("MODEL_CHOICE_FORBIDDEN"));
		ask(user, QUESTION).andExpect(status().isOk()).andExpect(jsonPath("$.model").value("claude-opus-5-5"));

		assertThat(jdbc.queryForObject("SELECT count(*) FROM api_usage WHERE kind = 'QUERY'", Long.class))
			.isEqualTo(3);
	}

	/**
	 * Checks that, without active documents, the answer says so without calling the model and
	 * the question is not counted.
	 */
	@Test
	void answersWithoutTheModelWhenNoDocumentIsActive() throws Exception {
		String token = login(user("caio@example.com", UserRole.USER));

		ask(token, QUESTION).andExpect(status().isOk())
			.andExpect(jsonPath("$.answer").value("No document is available to answer questions yet."))
			.andExpect(jsonPath("$.model").doesNotExist())
			.andExpect(jsonPath("$.citations").isEmpty());

		verify(chatModel, never()).call(any(Prompt.class));
		assertThat(jdbc.queryForObject("SELECT count(*) FROM api_usage", Long.class)).isZero();
	}

	/**
	 * Activates the Joint Resolution 1 with one passage that has the embedding of the questions.
	 */
	private void activatePassage() {
		Document document = documents.findByCode("RES_CONJ_1").orElseThrow();
		document.setStatus(DocumentStatus.ACTIVE);
		documents.save(document);
		chunks.save(new DocumentChunk(document, 0, "Art. 10",
				"O consentimento deve ter prazo de validade compatível com as finalidades.", 20, EMBEDDING));
	}

	/**
	 * Saves an active user with the test password.
	 *
	 * @param email email of the user
	 * @param role role of the user
	 * @return the email
	 */
	private String user(String email, UserRole role) {
		AppUser user = new AppUser(email, "Ana", LocalDate.of(1990, 5, 10));
		user.setStatus(UserStatus.ACTIVE);
		user.setRole(role);
		user.setPasswordHash(passwordEncoder.encode(PASSWORD));
		users.save(user);
		return email;
	}

	/**
	 * Logs in with the test password.
	 *
	 * @param email email of the user
	 * @return the access token
	 * @throws Exception if the request fails
	 */
	private String login(String email) throws Exception {
		String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
			.content("{\"email\": \"" + email + "\", \"password\": \"" + PASSWORD + "\"}"))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString();
		return JsonPath.read(body, "$.accessToken");
	}

	/**
	 * Sends a question.
	 *
	 * @param token access token
	 * @param json body of the request
	 * @return the result
	 * @throws Exception if the request fails
	 */
	private ResultActions ask(String token, String json) throws Exception {
		return mvc.perform(post("/api/questions").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
			.contentType(MediaType.APPLICATION_JSON)
			.content(json));
	}

	/**
	 * Creates a normalized embedding with the dimensions of the model.
	 *
	 * @return the embedding
	 */
	private static float[] embedding() {
		float[] embedding = new float[DocumentChunk.EMBEDDING_DIMENSIONS];
		embedding[0] = 1;
		return embedding;
	}

}
