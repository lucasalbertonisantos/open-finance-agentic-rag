package com.openfinance.assistant.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Description of the API in OpenAPI, shown by Swagger UI at {@code /swagger-ui.html}. Every
 * operation needs the access token, except the ones marked as public in the controllers.
 */
@Configuration
public class OpenApiConfig {

	/** Name of the security scheme of the access token. */
	public static final String BEARER = "bearer";

	/**
	 * Describes the API and how to send the access token.
	 *
	 * @return the OpenAPI description
	 */
	@Bean
	OpenAPI openApi() {
		return new OpenAPI()
			.info(new Info().title("Open Finance Agentic RAG")
				.version("v1")
				.description("""
						Assistant for the Open Finance Brasil regulations, manuals and API specifications. \
						The site at the root of this address is the easiest way to try it.

						To call the protected APIs: register in POST /api/users, confirm with the code sent \
						by email in POST /api/users/activation, log in with POST /api/auth/login and paste \
						the accessToken in Authorize.""")
				.license(new License().name("Personal study project, not affiliated with Open Finance Brasil")))
			.components(new Components().addSecuritySchemes(BEARER,
					new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
			.addSecurityItem(new SecurityRequirement().addList(BEARER));
	}

}
