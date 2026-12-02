package com.openfinance.assistant.config;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link OpenApiConfig}.
 */
class OpenApiConfigTest {

	/**
	 * Checks that the API is described with the bearer token required by default.
	 */
	@Test
	void describesTheBearerToken() {
		OpenAPI openApi = new OpenApiConfig().openApi();

		assertThat(openApi.getInfo().getTitle()).isEqualTo("Open Finance Agentic RAG");
		SecurityScheme scheme = openApi.getComponents().getSecuritySchemes().get(OpenApiConfig.BEARER);
		assertThat(scheme.getType()).isEqualTo(SecurityScheme.Type.HTTP);
		assertThat(scheme.getScheme()).isEqualTo("bearer");
		assertThat(scheme.getBearerFormat()).isEqualTo("JWT");
		assertThat(openApi.getSecurity()).singleElement()
			.satisfies(requirement -> assertThat(requirement).containsKey(OpenApiConfig.BEARER));
	}

}
