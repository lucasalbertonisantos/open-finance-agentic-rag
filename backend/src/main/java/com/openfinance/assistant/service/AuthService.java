package com.openfinance.assistant.service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.openfinance.assistant.config.SecurityConfig;
import com.openfinance.assistant.config.SecurityProperties;
import com.openfinance.assistant.entity.AppUser;
import com.openfinance.assistant.entity.RefreshToken;
import com.openfinance.assistant.entity.UserStatus;
import com.openfinance.assistant.exception.InvalidCredentialsException;
import com.openfinance.assistant.model.AuthTokens;
import com.openfinance.assistant.repository.AppUserRepository;
import com.openfinance.assistant.repository.RefreshTokenRepository;
import com.openfinance.assistant.utils.SecureTokenUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Login and sessions. A session is a short access token (a signed JWT) and a refresh token.
 * Each refresh token works once: refreshing revokes it and issues another. If a revoked one is
 * used again, it was probably stolen, so every session of the user ends.
 */
@Slf4j
@Service
public class AuthService {

	private final AppUserRepository users;

	private final RefreshTokenRepository refreshTokens;

	private final PasswordEncoder passwordEncoder;

	private final JwtEncoder jwtEncoder;

	private final SecureTokenUtils secureTokens;

	private final SecurityProperties properties;

	private final Clock clock;

	/** Hash checked when the email is unknown, so the answer takes the same time. */
	private final String dummyHash;

	/**
	 * Creates the service.
	 *
	 * @param users user repository
	 * @param refreshTokens refresh token repository
	 * @param passwordEncoder password hashing
	 * @param jwtEncoder signs the access tokens
	 * @param secureTokens generates the refresh tokens
	 * @param properties security settings
	 * @param clock current time
	 */
	public AuthService(AppUserRepository users, RefreshTokenRepository refreshTokens, PasswordEncoder passwordEncoder,
			JwtEncoder jwtEncoder, SecureTokenUtils secureTokens, SecurityProperties properties, Clock clock) {
		this.users = users;
		this.refreshTokens = refreshTokens;
		this.passwordEncoder = passwordEncoder;
		this.jwtEncoder = jwtEncoder;
		this.secureTokens = secureTokens;
		this.properties = properties;
		this.clock = clock;
		this.dummyHash = passwordEncoder.encode(secureTokens.generate());
	}

	/**
	 * Logs a user in.
	 *
	 * @param email email of the user
	 * @param password password
	 * @return the tokens of the new session
	 * @throws InvalidCredentialsException if the email or password is wrong, or the account is
	 *         not active
	 */
	@Transactional
	public AuthTokens login(String email, String password) {
		Optional<AppUser> found = users.findByEmail(AppUser.normalizeEmail(email))
			.filter(user -> user.getStatus() == UserStatus.ACTIVE && user.getPasswordHash() != null);
		boolean matches = passwordEncoder.matches(password, found.map(AppUser::getPasswordHash).orElse(dummyHash));
		if (found.isEmpty() || !matches) {
			throw new InvalidCredentialsException("Invalid email or password");
		}
		return issue(found.get());
	}

	/**
	 * Exchanges a refresh token for new tokens.
	 *
	 * @param refreshToken refresh token
	 * @return the new tokens
	 * @throws InvalidCredentialsException if the token is unknown, revoked or expired, or the
	 *         account is not active
	 */
	@Transactional(noRollbackFor = InvalidCredentialsException.class)
	public AuthTokens refresh(String refreshToken) {
		Instant now = clock.instant();
		InvalidCredentialsException invalid = new InvalidCredentialsException("Invalid refresh token");
		RefreshToken current = refreshTokens.findByTokenHash(secureTokens.hash(refreshToken))
			.orElseThrow(() -> invalid);
		AppUser user = current.getUser();
		if (current.getRevokedAt() != null) {
			refreshTokens.revokeAll(user, now);
			log.warn("Revoked refresh token used again: every session of user {} ended", user.getId());
			throw invalid;
		}
		if (!now.isBefore(current.getExpiresAt()) || user.getStatus() != UserStatus.ACTIVE) {
			throw invalid;
		}
		current.revoke(now);
		return issue(user);
	}

	/**
	 * Ends a session by revoking its refresh token. An unknown token is ignored. The access
	 * token still works until it expires.
	 *
	 * @param refreshToken refresh token
	 */
	@Transactional
	public void logout(String refreshToken) {
		refreshTokens.findByTokenHash(secureTokens.hash(refreshToken)).ifPresent(token -> token.revoke(clock.instant()));
	}

	/**
	 * Issues an access token and a refresh token.
	 *
	 * @param user user of the session
	 * @return the tokens
	 */
	private AuthTokens issue(AppUser user) {
		Instant now = clock.instant();
		JwtClaimsSet claims = JwtClaimsSet.builder()
			.issuer(properties.issuer())
			.subject(String.valueOf(user.getId()))
			.issuedAt(now)
			.expiresAt(now.plus(properties.accessTokenValidity()))
			.claim(SecurityConfig.ROLES_CLAIM, List.of(user.getRole().name()))
			.build();
		String accessToken = jwtEncoder
			.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
			.getTokenValue();
		String refreshToken = secureTokens.generate();
		refreshTokens.save(new RefreshToken(user, secureTokens.hash(refreshToken),
				now.plus(properties.refreshTokenValidity())));
		return new AuthTokens(accessToken, properties.accessTokenValidity(), refreshToken);
	}

}
