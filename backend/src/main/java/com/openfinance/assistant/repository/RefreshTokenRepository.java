package com.openfinance.assistant.repository;

import java.time.Instant;
import java.util.Optional;

import com.openfinance.assistant.entity.AppUser;
import com.openfinance.assistant.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

/**
 * Access to the refresh tokens.
 */
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

	/**
	 * Finds a refresh token by its hash.
	 *
	 * @param tokenHash SHA-256 of the token
	 * @return the token, or empty
	 */
	Optional<RefreshToken> findByTokenHash(String tokenHash);

	/**
	 * Revokes every refresh token of a user that is still valid.
	 *
	 * @param user owner of the tokens
	 * @param now time of the revocation
	 * @return the number of revoked tokens
	 */
	@Transactional
	@Modifying
	@Query("update RefreshToken token set token.revokedAt = :now where token.user = :user and token.revokedAt is null")
	int revokeAll(@Param("user") AppUser user, @Param("now") Instant now);

}
