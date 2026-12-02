package com.openfinance.assistant.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import com.openfinance.assistant.config.UsageProperties;
import com.openfinance.assistant.entity.ApiUsage;
import com.openfinance.assistant.entity.AppUser;
import com.openfinance.assistant.entity.UsageKind;
import com.openfinance.assistant.entity.UserRole;
import com.openfinance.assistant.exception.InvalidCredentialsException;
import com.openfinance.assistant.exception.UsageLimitExceededException;
import com.openfinance.assistant.model.UsageOverview;
import com.openfinance.assistant.model.UsagePeriod;
import com.openfinance.assistant.repository.ApiUsageRepository;
import com.openfinance.assistant.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Monthly limits of API calls, counted per period that starts on the day of the registration.
 * Questions to the model have a limit per user and a limit per IP, which only matters when
 * users share an IP, because it is larger than the limit per user. Administrators have no
 * limits and their calls are not counted.
 */
@Service
@RequiredArgsConstructor
public class UsageLimitService {

	private final AppUserRepository users;

	private final ApiUsageRepository usage;

	private final UsageProperties limits;

	private final Clock clock;

	/**
	 * Checks whether a user can call an API that does not ask the model.
	 *
	 * @param userId id of the user
	 * @return {@code true} if the call must be counted, {@code false} for administrators
	 * @throws InvalidCredentialsException if the user is not active
	 * @throws UsageLimitExceededException if the limit was reached
	 */
	@Transactional(readOnly = true)
	public boolean checkOther(long userId) {
		AppUser user = activeUser(userId);
		if (user.getRole() == UserRole.ADMIN) {
			return false;
		}
		UsagePeriod period = periodOf(user);
		if (usage.countByUserAndKindAndCreatedAtGreaterThanEqual(user, UsageKind.OTHER,
				period.startInstant()) >= limits.otherLimit()) {
			throw exceeded("Monthly limit of " + limits.otherLimit() + " API calls reached", period);
		}
		return true;
	}

	/**
	 * Checks whether a user can ask the model, for the API that will call it.
	 *
	 * @param userId id of the user
	 * @param ip IP of the request
	 * @return {@code true} if the call must be counted, {@code false} for administrators
	 * @throws InvalidCredentialsException if the user is not active
	 * @throws UsageLimitExceededException if the limit of the user or of the IP was reached
	 */
	@Transactional(readOnly = true)
	public boolean checkQuery(long userId, String ip) {
		AppUser user = activeUser(userId);
		if (user.getRole() == UserRole.ADMIN) {
			return false;
		}
		UsagePeriod period = periodOf(user);
		if (usage.countByUserAndKindAndCreatedAtGreaterThanEqual(user, UsageKind.QUERY,
				period.startInstant()) >= limits.queryLimit()) {
			throw exceeded("Monthly limit of " + limits.queryLimit() + " questions reached", period);
		}
		if (usage.countByIpAndKindAndCreatedAtGreaterThanEqual(ip, UsageKind.QUERY,
				period.startInstant()) >= limits.sharedIpQueryLimit()) {
			throw exceeded("Monthly limit of " + limits.sharedIpQueryLimit()
					+ " questions for users of this IP address reached", period);
		}
		return true;
	}

	/**
	 * Counts a successful call.
	 *
	 * @param userId id of the user
	 * @param kind kind of call
	 * @param ip IP of the request
	 */
	@Transactional
	public void record(long userId, UsageKind kind, String ip) {
		usage.save(new ApiUsage(users.getReferenceById(userId), kind, ip, clock.instant()));
	}

	/**
	 * Gives the usage of a user in the current period.
	 *
	 * @param userId id of the user
	 * @return the usage and the limits
	 * @throws InvalidCredentialsException if the user is not active
	 */
	@Transactional(readOnly = true)
	public UsageOverview overview(long userId) {
		AppUser user = activeUser(userId);
		UsagePeriod period = periodOf(user);
		return new UsageOverview(period,
				usage.countByUserAndKindAndCreatedAtGreaterThanEqual(user, UsageKind.QUERY, period.startInstant()),
				limits.queryLimit(),
				usage.countByUserAndKindAndCreatedAtGreaterThanEqual(user, UsageKind.OTHER, period.startInstant()),
				limits.otherLimit());
	}

	/**
	 * Finds the current period of a user.
	 *
	 * @param user user
	 * @return the period
	 */
	private UsagePeriod periodOf(AppUser user) {
		return UsagePeriod.containing(LocalDate.ofInstant(user.getCreatedAt(), ZoneOffset.UTC), LocalDate.now(clock));
	}

	/**
	 * Finds an active user.
	 *
	 * @param userId id of the user
	 * @return the user
	 * @throws InvalidCredentialsException if the user is not active
	 */
	private AppUser activeUser(long userId) {
		return users.findActiveById(userId)
			.orElseThrow(() -> new InvalidCredentialsException("The account is not active"));
	}

	/**
	 * Creates the error of a reached limit.
	 *
	 * @param reached what was reached
	 * @param period current period
	 * @return the error, with the day the counters renew
	 */
	private static UsageLimitExceededException exceeded(String reached, UsagePeriod period) {
		return new UsageLimitExceededException(reached + "; it renews on " + period.end());
	}

}
