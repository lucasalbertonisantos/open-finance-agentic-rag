package com.openfinance.assistant.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;

/**
 * Unit tests for the token beans of {@link SecurityConfig}.
 */
class SecurityConfigTest {

	private static final SecurityProperties PROPERTIES = new SecurityProperties(
			"test-secret-used-only-by-the-tests-0123456789", "open-finance-agentic-rag", Duration.ofMinutes(15),
			Duration.ofDays(7));

	private final SecurityConfig config = new SecurityConfig();

	/**
	 * Checks that a token signed by the encoder is accepted by the decoder and turned into
	 * Spring roles.
	 */
	@Test
	void acceptsItsOwnTokensAndReadsTheRoles() {
		String token = encode(config.jwtEncoder(PROPERTIES), "open-finance-agentic-rag");

		Jwt jwt = config.jwtDecoder(PROPERTIES).decode(token);

		assertThat(jwt.getSubject()).isEqualTo("7");
		assertThat(SecurityConfig.jwtAuthenticationConverter().convert(jwt).getAuthorities())
			.extracting(GrantedAuthority::getAuthority)
			.contains("ROLE_ADMIN");
	}

	/**
	 * Checks that tokens of another issuer or signed with another secret are rejected.
	 */
	@Test
	void rejectsTokensOfOtherIssuersOrSecrets() {
		JwtDecoder decoder = config.jwtDecoder(PROPERTIES);
		SecurityProperties other = new SecurityProperties("another-secret-with-more-than-32-bytes-abcdef",
				PROPERTIES.issuer(), Duration.ofMinutes(15), Duration.ofDays(7));

		assertThatThrownBy(() -> decoder.decode(encode(config.jwtEncoder(PROPERTIES), "someone-else")))
			.isInstanceOf(JwtException.class);
		assertThatThrownBy(() -> decoder.decode(encode(config.jwtEncoder(other), PROPERTIES.issuer())))
			.isInstanceOf(JwtException.class);
	}

	/**
	 * Checks that a short secret stops the application.
	 */
	@Test
	void rejectsAShortSecret() {
		SecurityProperties weak = new SecurityProperties("short", "issuer", Duration.ofMinutes(15), Duration.ofDays(7));

		assertThatThrownBy(() -> SecurityConfig.secretKey(weak)).isInstanceOf(IllegalStateException.class)
			.hasMessageContaining("at least 32 bytes");
	}

	/**
	 * Signs a token of user 7 with the administrator role.
	 *
	 * @param encoder encoder
	 * @param issuer issuer of the token
	 * @return the signed token
	 */
	private static String encode(JwtEncoder encoder, String issuer) {
		Instant now = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
			.issuer(issuer)
			.subject("7")
			.issuedAt(now)
			.expiresAt(now.plusSeconds(60))
			.claim(SecurityConfig.ROLES_CLAIM, List.of("ADMIN"))
			.build();
		return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
			.getTokenValue();
	}

}
