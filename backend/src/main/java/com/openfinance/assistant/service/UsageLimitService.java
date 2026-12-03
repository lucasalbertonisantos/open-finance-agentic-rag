package com.openfinance.assistant.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;

import com.openfinance.assistant.config.UsageProperties;
import com.openfinance.assistant.entity.ApiUsage;
import com.openfinance.assistant.entity.AppUser;
import com.openfinance.assistant.entity.QueryLimitMonth;
import com.openfinance.assistant.entity.ReleaseScope;
import com.openfinance.assistant.entity.UsageKind;
import com.openfinance.assistant.entity.UserRole;
import com.openfinance.assistant.exception.InvalidCredentialsException;
import com.openfinance.assistant.exception.ServiceLimitReachedException;
import com.openfinance.assistant.exception.UsageLimitExceededException;
import com.openfinance.assistant.model.QueryCapacity;
import com.openfinance.assistant.model.UsageOverview;
import com.openfinance.assistant.model.UsagePeriod;
import com.openfinance.assistant.repository.ApiUsageRepository;
import com.openfinance.assistant.repository.AppUserRepository;
import com.openfinance.assistant.repository.QueryLimitMonthRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Monthly limits of API calls, counted per calendar month in UTC: the counters renew on the
 * first day of each month.
 * <ul>
 * <li>Each user has a limit of questions to the model and of calls to the other APIs.</li>
 * <li>Users that share an IP have a limit of questions together.</li>
 * <li>The whole service has a limit of questions, administrators included, to cap the cost.
 * When it is reached the administrator is told by email, and only an administrator can release
 * the questions until the end of the month, for administrators only or for everyone.</li>
 * </ul>
 * Administrators have no limits of their own.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UsageLimitService {

	private final AppUserRepository users;

	private final ApiUsageRepository usage;

	private final QueryLimitMonthRepository limitMonths;

	private final UserEmailService emails;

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
		UsagePeriod period = currentPeriod();
		if (usage.countByUserAndKindAndCreatedAtGreaterThanEqual(user, UsageKind.OTHER,
				period.startInstant()) >= limits.otherLimit()) {
			throw exceeded("Monthly limit of " + limits.otherLimit() + " API calls reached", period);
		}
		return true;
	}

	/**
	 * Checks whether a user can ask the model, for the API that will call it. Every question
	 * that succeeds must then be recorded, administrators included.
	 *
	 * @param userId id of the user
	 * @param ip IP of the request
	 * @return the user, who may ask
	 * @throws InvalidCredentialsException if the user is not active
	 * @throws ServiceLimitReachedException if the service reached its limit and it was not
	 *         released for the user
	 * @throws UsageLimitExceededException if the limit of the user or of the IP was reached
	 */
	@Transactional(readOnly = true)
	public AppUser checkQuery(long userId, String ip) {
		AppUser user = activeUser(userId);
		boolean admin = user.getRole() == UserRole.ADMIN;
		QueryCapacity capacity = capacity();
		if (capacity.blocks(admin)) {
			throw new ServiceLimitReachedException("The service reached its monthly limit of " + capacity.limit()
					+ " questions; questions are blocked until " + capacity.period().end());
		}
		if (admin) {
			return user;
		}
		UsagePeriod period = capacity.period();
		if (usage.countByUserAndKindAndCreatedAtGreaterThanEqual(user, UsageKind.QUERY,
				period.startInstant()) >= limits.queryLimit()) {
			throw exceeded("Monthly limit of " + limits.queryLimit() + " questions reached", period);
		}
		if (usage.countByIpAndKindAndCreatedAtGreaterThanEqualAndUserRoleNot(ip, UsageKind.QUERY,
				period.startInstant(), UserRole.ADMIN) >= limits.sharedIpQueryLimit()) {
			throw exceeded("Monthly limit of " + limits.sharedIpQueryLimit()
					+ " questions for users of this IP address reached", period);
		}
		return user;
	}

	/**
	 * Counts a successful call. When a question makes the service reach its limit, the
	 * administrator is told once in the month.
	 *
	 * @param userId id of the user
	 * @param kind kind of call
	 * @param ip IP of the request
	 */
	@Transactional
	public void record(long userId, UsageKind kind, String ip) {
		save(userId, kind, ip, null, null);
	}

	/**
	 * Counts a question answered by a model. When it makes the service reach its limit, the
	 * administrator is told once in the month.
	 *
	 * @param userId id of the user
	 * @param ip IP of the request
	 * @param model model that answered
	 * @param bestSimilarity similarity between the question and its closest passage
	 */
	@Transactional
	public void recordQuery(long userId, String ip, String model, Double bestSimilarity) {
		save(userId, UsageKind.QUERY, ip, model, bestSimilarity);
	}

	/**
	 * Saves a call and, for a question, tells the administrator when the limit is reached.
	 *
	 * @param userId id of the user
	 * @param kind kind of call
	 * @param ip IP of the request
	 * @param model model that answered, or {@code null}
	 * @param bestSimilarity similarity between a question and its closest passage, or
	 *        {@code null}
	 */
	private void save(long userId, UsageKind kind, String ip, String model, Double bestSimilarity) {
		Instant now = clock.instant();
		usage.save(new ApiUsage(users.getReferenceById(userId), kind, ip, model, bestSimilarity, now));
		if (kind == UsageKind.QUERY) {
			QueryCapacity capacity = capacity();
			if (capacity.reached() && limitMonths.markNotified(capacity.period().start(), now) == 1) {
				log.warn("The service reached its monthly limit of {} questions", capacity.limit());
				notifyAdministrator(capacity);
			}
		}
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
		UsagePeriod period = currentPeriod();
		return new UsageOverview(period,
				usage.countByUserAndKindAndCreatedAtGreaterThanEqual(user, UsageKind.QUERY, period.startInstant()),
				limits.queryLimit(),
				usage.countByUserAndKindAndCreatedAtGreaterThanEqual(user, UsageKind.OTHER, period.startInstant()),
				limits.otherLimit());
	}

	/**
	 * Gives the limit of questions of the service in the current month.
	 *
	 * @return the questions of the month, the limit and who can still ask
	 */
	@Transactional(readOnly = true)
	public QueryCapacity capacity() {
		UsagePeriod period = currentPeriod();
		ReleaseScope release = limitMonths.findById(period.start())
			.map(QueryLimitMonth::getReleaseScope)
			.orElse(ReleaseScope.NONE);
		return new QueryCapacity(period, usage.countByKindAndCreatedAtGreaterThanEqual(UsageKind.QUERY,
				period.startInstant()), limits.serviceQueryLimit(), release);
	}

	/**
	 * Changes, until the end of the month, who can ask after the limit of the service.
	 *
	 * @param scope who can ask: nobody, administrators only or everyone
	 * @param adminId id of the administrator that changes it
	 * @return the limit of the service after the change
	 */
	@Transactional
	public QueryCapacity release(ReleaseScope scope, long adminId) {
		LocalDate month = currentPeriod().start();
		QueryLimitMonth state = limitMonths.findById(month).orElseGet(() -> new QueryLimitMonth(month));
		state.release(scope, adminId, clock.instant());
		limitMonths.save(state);
		log.warn("Administrator {} set the release of the questions of {} to {}", adminId, month, scope);
		return capacity();
	}

	/**
	 * Tells the administrator that the limit was reached. A failure of the email does not undo
	 * the question, which was already answered; it is logged, and the state remains visible in
	 * the administration API.
	 *
	 * @param capacity limit of the service
	 */
	private void notifyAdministrator(QueryCapacity capacity) {
		try {
			emails.sendServiceLimitReached(capacity.limit(), capacity.period().end());
		}
		catch (RuntimeException ex) {
			log.error("Could not tell the administrator that the limit of questions was reached", ex);
		}
	}

	/**
	 * Finds the current period, the calendar month in UTC.
	 *
	 * @return the period
	 */
	private UsagePeriod currentPeriod() {
		return UsagePeriod.containing(LocalDate.now(clock));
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
