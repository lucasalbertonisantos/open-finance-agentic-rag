package com.openfinance.assistant.config;

import java.nio.charset.StandardCharsets;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Security of the API. Requests are stateless: each one carries an access token (a JWT signed
 * by this application) in the {@code Authorization: Bearer} header. Only the registration,
 * confirmation and login endpoints, and the API documentation, are public; the documents need
 * the administrator role.
 */
@Configuration
@EnableConfigurationProperties(SecurityProperties.class)
public class SecurityConfig {

	/** Claim of the access token with the roles of the user. */
	public static final String ROLES_CLAIM = "roles";

	private static final int MIN_SECRET_BYTES = 32;

	private static final String[] PUBLIC_POSTS = { "/api/users", "/api/users/activation", "/api/users/password-reset",
			"/api/users/password-reset/confirmation", "/api/users/deletion/confirmation", "/api/auth/login",
			"/api/auth/refresh", "/api/auth/logout" };

	/**
	 * Defines which requests need a token and which role.
	 *
	 * @param http security builder
	 * @return the filter chain
	 * @throws Exception if the chain cannot be built
	 */
	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		http.csrf(csrf -> csrf.disable())
			.httpBasic(basic -> basic.disable())
			.formLogin(form -> form.disable())
			.logout(logout -> logout.disable())
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.authorizeHttpRequests(requests -> requests.requestMatchers(HttpMethod.POST, PUBLIC_POSTS)
				.permitAll()
				.requestMatchers("/actuator/health", "/actuator/health/**", "/error")
				.permitAll()
				.requestMatchers(HttpMethod.GET, "/v3/api-docs", "/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**")
				.permitAll()
				.requestMatchers("/api/documents/**", "/api/admin/**")
				.hasRole("ADMIN")
				.anyRequest()
				.authenticated())
			.oauth2ResourceServer(resourceServer -> resourceServer
				.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));
		return http.build();
	}

	/**
	 * Signs the access tokens.
	 *
	 * @param properties security settings
	 * @return the encoder
	 */
	@Bean
	JwtEncoder jwtEncoder(SecurityProperties properties) {
		return NimbusJwtEncoder.withSecretKey(secretKey(properties)).build();
	}

	/**
	 * Checks the signature, the expiry and the issuer of the access tokens.
	 *
	 * @param properties security settings
	 * @return the decoder
	 */
	@Bean
	JwtDecoder jwtDecoder(SecurityProperties properties) {
		NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(secretKey(properties))
			.macAlgorithm(MacAlgorithm.HS256)
			.build();
		decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(properties.issuer()));
		return decoder;
	}

	/**
	 * Hashes the passwords with BCrypt. The hash starts with the algorithm, so it can change
	 * later without losing the old passwords.
	 *
	 * @return the password encoder
	 */
	@Bean
	PasswordEncoder passwordEncoder() {
		return PasswordEncoderFactories.createDelegatingPasswordEncoder();
	}

	/**
	 * Turns the roles claim of the token into Spring roles, such as {@code ROLE_ADMIN}.
	 *
	 * @return the converter
	 */
	static JwtAuthenticationConverter jwtAuthenticationConverter() {
		JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
		authorities.setAuthoritiesClaimName(ROLES_CLAIM);
		authorities.setAuthorityPrefix("ROLE_");
		JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
		converter.setJwtGrantedAuthoritiesConverter(authorities);
		return converter;
	}

	/**
	 * Builds the HMAC key from the configured secret.
	 *
	 * @param properties security settings
	 * @return the key
	 * @throws IllegalStateException if the secret is shorter than 32 bytes
	 */
	static SecretKey secretKey(SecurityProperties properties) {
		byte[] secret = properties.jwtSecret().getBytes(StandardCharsets.UTF_8);
		if (secret.length < MIN_SECRET_BYTES) {
			throw new IllegalStateException(
					"openfinance.security.jwt-secret must have at least " + MIN_SECRET_BYTES + " bytes");
		}
		return new SecretKeySpec(secret, "HmacSHA256");
	}

}
