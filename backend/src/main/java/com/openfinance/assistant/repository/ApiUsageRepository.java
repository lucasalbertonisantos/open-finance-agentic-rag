package com.openfinance.assistant.repository;

import java.time.Instant;

import com.openfinance.assistant.entity.ApiUsage;
import com.openfinance.assistant.entity.AppUser;
import com.openfinance.assistant.entity.UsageKind;
import com.openfinance.assistant.entity.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Access to the API calls counted for the monthly limits.
 */
public interface ApiUsageRepository extends JpaRepository<ApiUsage, Long> {

	/**
	 * Counts the calls of a user since a moment.
	 *
	 * @param user user that made the calls
	 * @param kind kind of call
	 * @param since start of the period
	 * @return the number of calls
	 */
	long countByUserAndKindAndCreatedAtGreaterThanEqual(AppUser user, UsageKind kind, Instant since);

	/**
	 * Counts the calls made from an IP since a moment, leaving out the users of a role.
	 *
	 * @param ip IP of the calls
	 * @param kind kind of call
	 * @param since start of the period
	 * @param role role to leave out, the administrators
	 * @return the number of calls
	 */
	long countByIpAndKindAndCreatedAtGreaterThanEqualAndUserRoleNot(String ip, UsageKind kind, Instant since,
			UserRole role);

	/**
	 * Counts the calls of every user since a moment.
	 *
	 * @param kind kind of call
	 * @param since start of the period
	 * @return the number of calls
	 */
	long countByKindAndCreatedAtGreaterThanEqual(UsageKind kind, Instant since);

	/**
	 * Counts the calls of every user since a moment, leaving out the users of a role.
	 *
	 * @param kind kind of call
	 * @param since start of the period
	 * @param role role to leave out, the administrators
	 * @return the number of calls
	 */
	long countByKindAndCreatedAtGreaterThanEqualAndUserRoleNot(UsageKind kind, Instant since, UserRole role);

}
