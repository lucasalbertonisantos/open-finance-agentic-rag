package com.openfinance.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import com.openfinance.assistant.UserFixtures;
import com.openfinance.assistant.config.SecurityProperties;
import com.openfinance.assistant.entity.AppUser;
import com.openfinance.assistant.entity.RefreshToken;
import com.openfinance.assistant.entity.UserRole;
import com.openfinance.assistant.entity.UserStatus;
import com.openfinance.assistant.exception.InvalidCredentialsException;
import com.openfinance.assistant.model.AuthTokens;
import com.openfinance.assistant.repository.AppUserRepository;
import com.openfinance.assistant.repository.RefreshTokenRepository;
import com.openfinance.assistant.utils.SecureTokenUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/**
 * Unit tests for {@link AuthService}, with a real JWT encoder.
 */
class AuthServiceTest {

	private static final Instant NOW = Instant.parse("2026-12-02T10:00:00Z");

	private static final SecretKey KEY = new SecretKeySpec(
			"test-secret-used-only-by-the-tests-0123456789".getBytes(StandardCharsets.UTF_8), "HmacSHA256");

	private final AppUserRepository users = mock(AppUserRepository.class);

	private final RefreshTokenRepository refreshTokens = mock(RefreshTokenRepository.class);

	private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);

	private final SecureTokenUtils secureTokens = mock(SecureTokenUtils.class);

	private final AtomicInteger generated = new AtomicInteger();

	private AuthService service;

	private AppUser user;

	/**
	 * Creates the service with predictable tokens and an active user with a password.
	 */
	@BeforeEach
	void createService() {
		when(secureTokens.generate()).thenAnswer(call -> "refresh-" + generated.incrementAndGet());
		when(secureTokens.hash(anyString())).thenAnswer(call -> "hash-" + call.getArgument(0));
		when(passwordEncoder.encode(anyString())).thenReturn("{bcrypt}dummy");
		service = new AuthService(users, refreshTokens, passwordEncoder, NimbusJwtEncoder.withSecretKey(KEY).build(),
				secureTokens, new SecurityProperties("unused", "open-finance-agentic-rag", Duration.ofMinutes(15),
						Duration.ofDays(7)),
				Clock.fixed(NOW, ZoneOffset.UTC));
		user = UserFixtures.user(UserStatus.ACTIVE);
		user.setPasswordHash("{bcrypt}real");
		when(users.findByEmail("ana@example.com")).thenReturn(Optional.of(user));
	}

	/**
	 * Checks that a login issues a signed access token with the user and its role, and stores
	 * only the hash of the refresh token.
	 */
	@Test
	void logsIn() {
		when(passwordEncoder.matches("secret", "{bcrypt}real")).thenReturn(true);

		AuthTokens tokens = service.login(" ANA@example.com", "secret");

		Jwt jwt = decode(tokens.accessToken());
		assertThat(jwt.getSubject()).isEqualTo("7");
		assertThat(jwt.getClaimAsStringList("roles")).containsExactly("USER");
		assertThat(jwt.getClaimAsString("iss")).isEqualTo("open-finance-agentic-rag");
		assertThat(jwt.getIssuedAt()).isEqualTo(NOW);
		assertThat(jwt.getExpiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(15)));
		assertThat(tokens.accessTokenValidity()).isEqualTo(Duration.ofMinutes(15));
		assertThat(tokens.refreshToken()).isEqualTo("refresh-2");
		RefreshToken saved = savedRefreshToken();
		assertThat(saved.getTokenHash()).isEqualTo("hash-refresh-2");
		assertThat(saved.getExpiresAt()).isEqualTo(NOW.plus(Duration.ofDays(7)));
	}

	/**
	 * Checks that a wrong password, an unknown email and an account without password are
	 * rejected with the same message, and that the unknown email still checks a hash.
	 */
	@Test
	void rejectsWrongCredentials() {
		assertThatThrownBy(() -> service.login("ana@example.com", "wrong"))
			.isInstanceOf(InvalidCredentialsException.class)
			.hasMessage("Invalid email or password");

		assertThatThrownBy(() -> service.login("nobody@example.com", "secret"))
			.isInstanceOf(InvalidCredentialsException.class)
			.hasMessage("Invalid email or password");
		verify(passwordEncoder).matches("secret", "{bcrypt}dummy");

		AppUser pending = UserFixtures.user("pending@example.com", UserStatus.PENDING, UserRole.USER);
		when(users.findByEmail("pending@example.com")).thenReturn(Optional.of(pending));
		assertThatThrownBy(() -> service.login("pending@example.com", "secret"))
			.isInstanceOf(InvalidCredentialsException.class);

		AppUser activeWithoutPassword = UserFixtures.user("nopass@example.com", UserStatus.ACTIVE, UserRole.USER);
		when(users.findByEmail("nopass@example.com")).thenReturn(Optional.of(activeWithoutPassword));
		assertThatThrownBy(() -> service.login("nopass@example.com", "secret"))
			.isInstanceOf(InvalidCredentialsException.class);
		verify(refreshTokens, never()).save(any());
	}

	/**
	 * Checks that a refresh revokes the token used and issues new ones.
	 */
	@Test
	void rotatesTheRefreshToken() {
		RefreshToken current = refreshToken(NOW.plusSeconds(60));

		AuthTokens tokens = service.refresh("old");

		assertThat(current.getRevokedAt()).isEqualTo(NOW);
		assertThat(tokens.refreshToken()).isEqualTo("refresh-2");
		assertThat(decode(tokens.accessToken()).getSubject()).isEqualTo("7");
	}

	/**
	 * Checks that a revoked token used again ends every session of the user.
	 */
	@Test
	void endsEverySessionWhenARevokedTokenIsUsedAgain() {
		RefreshToken current = refreshToken(NOW.plusSeconds(60));
		current.revoke(NOW.minusSeconds(5));

		assertThatThrownBy(() -> service.refresh("old")).isInstanceOf(InvalidCredentialsException.class)
			.hasMessage("Invalid refresh token");

		verify(refreshTokens).revokeAll(user, NOW);
		assertThat(current.getRevokedAt()).isEqualTo(NOW.minusSeconds(5));
	}

	/**
	 * Checks that unknown and expired tokens, and tokens of users that are not active, are
	 * rejected without ending the other sessions.
	 */
	@Test
	void rejectsInvalidRefreshTokens() {
		assertThatThrownBy(() -> service.refresh("unknown")).isInstanceOf(InvalidCredentialsException.class);

		refreshToken(NOW);
		assertThatThrownBy(() -> service.refresh("old")).isInstanceOf(InvalidCredentialsException.class);

		RefreshToken valid = refreshToken(NOW.plusSeconds(60));
		user.setStatus(UserStatus.DELETED);
		assertThatThrownBy(() -> service.refresh("old")).isInstanceOf(InvalidCredentialsException.class);

		assertThat(valid.getRevokedAt()).isNull();
		verify(refreshTokens, never()).revokeAll(any(), any());
	}

	/**
	 * Checks that a logout revokes the token and ignores unknown ones.
	 */
	@Test
	void logsOut() {
		RefreshToken current = refreshToken(NOW.plusSeconds(60));

		service.logout("old");
		service.logout("unknown");

		assertThat(current.getRevokedAt()).isEqualTo(NOW);
	}

	/**
	 * Stores the refresh token "old" of the user.
	 *
	 * @param expiresAt end of validity
	 * @return the stored token
	 */
	private RefreshToken refreshToken(Instant expiresAt) {
		RefreshToken token = new RefreshToken(user, "hash-old", expiresAt);
		when(refreshTokens.findByTokenHash("hash-old")).thenReturn(Optional.of(token));
		return token;
	}

	/**
	 * Gets the refresh token saved by the service.
	 *
	 * @return the saved token
	 */
	private RefreshToken savedRefreshToken() {
		ArgumentCaptor<RefreshToken> token = ArgumentCaptor.forClass(RefreshToken.class);
		verify(refreshTokens).save(token.capture());
		return token.getValue();
	}

	/**
	 * Reads an access token checking only its signature, because the clock of the test is
	 * fixed.
	 *
	 * @param token access token
	 * @return the decoded token
	 */
	private static Jwt decode(String token) {
		NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(KEY).build();
		decoder.setJwtValidator(jwt -> OAuth2TokenValidatorResult.success());
		return decoder.decode(token);
	}

}
