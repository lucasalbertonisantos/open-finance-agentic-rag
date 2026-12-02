package com.openfinance.assistant.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.openfinance.assistant.TestcontainersConfiguration;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Integration tests of the API documentation: it is public, lists the endpoints and marks
 * which ones need the access token.
 */
@Tag("integration")
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OpenApiDocsTests {

	@Autowired
	private MockMvc mvc;

	/**
	 * Checks the OpenAPI description: public operations have no security, the others use the
	 * global bearer token.
	 */
	@Test
	void describesTheApiWithoutAToken() throws Exception {
		mvc.perform(get("/v3/api-docs"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.info.title").value("Open Finance Agentic RAG"))
			.andExpect(jsonPath("$.components.securitySchemes.bearer.scheme").value("bearer"))
			.andExpect(jsonPath("$.security[0].bearer").exists())
			.andExpect(jsonPath("$.paths['/api/users'].post.security").isEmpty())
			.andExpect(jsonPath("$.paths['/api/auth/login'].post.security").isEmpty())
			.andExpect(jsonPath("$.paths['/api/users/me'].get.security").doesNotExist())
			.andExpect(jsonPath("$.paths['/api/documents'].get.tags[0]").value("Documents"));
	}

	/**
	 * Checks that Swagger UI opens without a token.
	 */
	@Test
	void opensSwaggerUiWithoutAToken() throws Exception {
		mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
	}

}
