package com.openfinance.assistant.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.openfinance.assistant.entity.AppUser;
import com.openfinance.assistant.entity.TokenPurpose;
import com.openfinance.assistant.entity.UserToken;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Access to the tokens sent by email.
 */
public interface UserTokenRepository extends JpaRepository<UserToken, Long> {

	/**
	 * Finds a token by its hash and purpose.
	 *
	 * @param tokenHash SHA-256 of the token
	 * @param purpose action the token confirms
	 * @return the token, or empty
	 */
	Optional<UserToken> findByTokenHashAndPurpose(String tokenHash, TokenPurpose purpose);

	/**
	 * Finds the tokens of a user for an action that were not used.
	 *
	 * @param user owner of the tokens
	 * @param purpose action the tokens confirm
	 * @return the tokens
	 */
	List<UserToken> findByUserAndPurposeAndUsedAtIsNull(AppUser user, TokenPurpose purpose);

	/**
	 * Counts the tokens of a user created after a moment.
	 *
	 * @param user owner of the tokens
	 * @param createdAfter start of the window
	 * @return the number of tokens
	 */
	long countByUserAndCreatedAtAfter(AppUser user, Instant createdAfter);

	/**
	 * Counts the tokens asked from an IP after a moment.
	 *
	 * @param requesterIp IP that asked for the tokens
	 * @param createdAfter start of the window
	 * @return the number of tokens
	 */
	long countByRequesterIpAndCreatedAtAfter(String requesterIp, Instant createdAfter);

}
