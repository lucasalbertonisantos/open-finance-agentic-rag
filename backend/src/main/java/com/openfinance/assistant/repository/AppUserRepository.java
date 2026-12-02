package com.openfinance.assistant.repository;

import java.time.Instant;
import java.util.Optional;

import com.openfinance.assistant.entity.AppUser;
import com.openfinance.assistant.entity.UserStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

/**
 * Access to the users.
 */
public interface AppUserRepository extends JpaRepository<AppUser, Long> {

	/**
	 * Finds a user by email.
	 *
	 * @param email email in lower case
	 * @return the user, or empty
	 */
	Optional<AppUser> findByEmail(String email);

	/**
	 * Finds a user that can use the API.
	 *
	 * @param id id of the user
	 * @return the user, or empty if it does not exist or is not active
	 */
	default Optional<AppUser> findActiveById(Long id) {
		return findById(id).filter(user -> user.getStatus() == UserStatus.ACTIVE);
	}

	/**
	 * Removes for good the users deleted before a moment. The database removes their tokens
	 * and usage with them. A user that registered again but did not confirm is still deleted,
	 * because the activation is what clears {@code deletedAt}.
	 *
	 * @param deletedBefore users deleted before this moment are removed
	 * @return the number of removed users
	 */
	@Transactional
	@Modifying
	@Query("delete from AppUser user where user.deletedAt < :deletedBefore")
	int deleteByDeletedAtBefore(@Param("deletedBefore") Instant deletedBefore);

}
