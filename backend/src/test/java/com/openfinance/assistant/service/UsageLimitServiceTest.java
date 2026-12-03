package com.openfinance.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;

import com.openfinance.assistant.UserFixtures;
import com.openfinance.assistant.config.UsageProperties;
import com.openfinance.assistant.entity.ApiUsage;
import com.openfinance.assistant.entity.AppUser;
import com.openfinance.assistant.entity.QueryLimitMonth;
import com.openfinance.assistant.entity.ReleaseScope;
import com.openfinance.assistant.entity.UsageKind;
import com.openfinance.assistant.entity.UserRole;
import com.openfinance.assistant.entity.UserStatus;
import com.openfinance.assistant.exception.InvalidCredentialsException;
import com.openfinance.assistant.exception.ServiceLimitReachedException;
import com.openfinance.assistant.exception.UsageLimitExceededException;
import com.openfinance.assistant.model.QueryCapacity;
import com.openfinance.assistant.model.UsageOverview;
import com.openfinance.assistant.model.UsagePeriod;
import com.openfinance.assistant.repository.ApiUsageRepository;
import com.openfinance.assistant.repository.AppUserRepository;
import com.openfinance.assistant.repository.QueryLimitMonthRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * Unit tests for {@link UsageLimitService}. On 2026-12-02 the period is December 2026, whatever
 * the day the user registered.
 */
class UsageLimitServiceTest {

	private static final Instant NOW = Instant.parse("2026-12-02T10:00:00Z");

	private static final Instant PERIOD_START = Instant.parse("2026-12-01T00:00:00Z");

	private static final LocalDate MONTH = LocalDate.of(2026, 12, 1);

	private static final String IP = "203.0.113.5";

	private final AppUserRepository users = mock(AppUserRepository.class);

	private final ApiUsageRepository usage = mock(ApiUsageRepository.class);

	private final QueryLimitMonthRepository limitMonths = mock(QueryLimitMonthRepository.class);

	private final UserEmailService emails = mock(UserEmailService.class);

	private final UsageLimitService service = new UsageLimitService(users, usage, limitMonths, emails,
			new UsageProperties(30, 60, 100, 1500), Clock.fixed(NOW, ZoneOffset.UTC));

	private final AppUser user = UserFixtures.user(UserStatus.ACTIVE);

	/**
	 * Makes user 7 active.
	 */
	@BeforeEach
	void activateUser() {
		when(users.findActiveById(7L)).thenReturn(Optional.of(user));
	}

	/**
	 * Checks the limit of the other APIs: the 100th call of the period is the last one.
	 */
	@Test
	void limitsTheOtherApis() {
		when(usage.countByUserAndKindAndCreatedAtGreaterThanEqual(user, UsageKind.OTHER, PERIOD_START))
			.thenReturn(99L);
		assertThat(service.checkOther(7)).isTrue();

		when(usage.countByUserAndKindAndCreatedAtGreaterThanEqual(user, UsageKind.OTHER, PERIOD_START))
			.thenReturn(100L);
		assertThatThrownBy(() -> service.checkOther(7)).isInstanceOf(UsageLimitExceededException.class)
			.hasMessage("Monthly limit of 100 API calls reached; it renews on 2027-01-01");
	}

	/**
	 * Checks the limits of the questions: 30 per user and 60 per IP, without the calls of the
	 * administrators.
	 */
	@Test
	void limitsTheQuestionsPerUserAndPerIp() {
		when(usage.countByUserAndKindAndCreatedAtGreaterThanEqual(user, UsageKind.QUERY, PERIOD_START))
			.thenReturn(29L);
		when(usage.countByIpAndKindAndCreatedAtGreaterThanEqualAndUserRoleNot(IP, UsageKind.QUERY, PERIOD_START,
				UserRole.ADMIN))
			.thenReturn(59L);
		assertThat(service.checkQuery(7, IP)).isSameAs(user);

		when(usage.countByIpAndKindAndCreatedAtGreaterThanEqualAndUserRoleNot(IP, UsageKind.QUERY, PERIOD_START,
				UserRole.ADMIN))
			.thenReturn(60L);
		assertThatThrownBy(() -> service.checkQuery(7, IP)).isInstanceOf(UsageLimitExceededException.class)
			.hasMessage("Monthly limit of 60 questions for users of this IP address reached; it renews on 2027-01-01");

		when(usage.countByUserAndKindAndCreatedAtGreaterThanEqual(user, UsageKind.QUERY, PERIOD_START))
			.thenReturn(30L);
		assertThatThrownBy(() -> service.checkQuery(7, IP)).isInstanceOf(UsageLimitExceededException.class)
			.hasMessage("Monthly limit of 30 questions reached; it renews on 2027-01-01");
	}

	/**
	 * Checks that administrators have no limits of their own.
	 */
	@Test
	void doesNotLimitAdministrators() {
		user.setRole(UserRole.ADMIN);
		when(usage.countByUserAndKindAndCreatedAtGreaterThanEqual(user, UsageKind.QUERY, PERIOD_START))
			.thenReturn(500L);

		assertThat(service.checkOther(7)).isFalse();
		assertThatNoException().isThrownBy(() -> service.checkQuery(7, IP));
	}

	/**
	 * Checks that the limit of the service blocks everyone, administrators included, when
	 * nothing was released.
	 */
	@Test
	void blocksEveryoneWhenTheServiceLimitIsReached() {
		when(usage.countByKindAndCreatedAtGreaterThanEqual(UsageKind.QUERY, PERIOD_START)).thenReturn(1500L);

		assertThatThrownBy(() -> service.checkQuery(7, IP)).isInstanceOf(ServiceLimitReachedException.class)
			.hasMessage("The service reached its monthly limit of 1500 questions; questions are blocked until 2027-01-01");
		user.setRole(UserRole.ADMIN);
		assertThatThrownBy(() -> service.checkQuery(7, IP)).isInstanceOf(ServiceLimitReachedException.class);
	}

	/**
	 * Checks the releases: ADMIN lets only administrators ask, ALL lets everyone ask.
	 */
	@Test
	void letsTheReleasedUsersAsk() {
		when(usage.countByKindAndCreatedAtGreaterThanEqual(UsageKind.QUERY, PERIOD_START)).thenReturn(1600L);
		QueryLimitMonth state = new QueryLimitMonth(MONTH);
		when(limitMonths.findById(MONTH)).thenReturn(Optional.of(state));

		state.release(ReleaseScope.ADMIN, 1, NOW);
		assertThatThrownBy(() -> service.checkQuery(7, IP)).isInstanceOf(ServiceLimitReachedException.class);
		user.setRole(UserRole.ADMIN);
		assertThatNoException().isThrownBy(() -> service.checkQuery(7, IP));

		user.setRole(UserRole.USER);
		state.release(ReleaseScope.ALL, 1, NOW);
		assertThatNoException().isThrownBy(() -> service.checkQuery(7, IP));
	}

	/**
	 * Checks that users that are not active are rejected.
	 */
	@Test
	void rejectsUsersThatAreNotActive() {
		assertThatThrownBy(() -> service.checkOther(8)).isInstanceOf(InvalidCredentialsException.class);
		assertThatThrownBy(() -> service.checkQuery(8, IP)).isInstanceOf(InvalidCredentialsException.class);
		assertThatThrownBy(() -> service.overview(8)).isInstanceOf(InvalidCredentialsException.class);
	}

	/**
	 * Checks that a call is recorded with its kind, IP and time, and that the administrator is
	 * not told while the limit of the service is not reached.
	 */
	@Test
	void recordsACall() {
		when(users.getReferenceById(7L)).thenReturn(user);
		when(usage.countByKindAndCreatedAtGreaterThanEqual(UsageKind.QUERY, PERIOD_START)).thenReturn(1499L);

		service.record(7, UsageKind.QUERY, IP);
		service.record(7, UsageKind.OTHER, IP);

		ArgumentCaptor<ApiUsage> saved = ArgumentCaptor.forClass(ApiUsage.class);
		verify(usage, times(2)).save(saved.capture());
		assertThat(saved.getAllValues().get(0).getUser()).isSameAs(user);
		assertThat(saved.getAllValues().get(0).getKind()).isEqualTo(UsageKind.QUERY);
		assertThat(saved.getAllValues().get(0).getIp()).isEqualTo(IP);
		assertThat(saved.getAllValues().get(0).getCreatedAt()).isEqualTo(NOW);
		verify(limitMonths, never()).markNotified(any(), any());
		verifyNoInteractions(emails);
	}

	/**
	 * Checks that a question is recorded with the model that answered it and the similarity of
	 * the closest passage.
	 */
	@Test
	void recordsTheModelOfAQuestion() {
		when(users.getReferenceById(7L)).thenReturn(user);

		service.recordQuery(7, IP, "claude-haiku-5-5", 0.86);

		ArgumentCaptor<ApiUsage> saved = ArgumentCaptor.forClass(ApiUsage.class);
		verify(usage).save(saved.capture());
		assertThat(saved.getValue().getKind()).isEqualTo(UsageKind.QUERY);
		assertThat(saved.getValue().getModel()).isEqualTo("claude-haiku-5-5");
		assertThat(saved.getValue().getBestSimilarity()).isEqualTo(0.86);
	}

	/**
	 * Checks that the question that reaches the limit tells the administrator, only once in
	 * the month.
	 */
	@Test
	void tellsTheAdministratorOnceWhenTheLimitIsReached() {
		when(users.getReferenceById(7L)).thenReturn(user);
		when(usage.countByKindAndCreatedAtGreaterThanEqual(UsageKind.QUERY, PERIOD_START)).thenReturn(1500L);
		when(limitMonths.markNotified(MONTH, NOW)).thenReturn(1, 0);

		service.record(7, UsageKind.QUERY, IP);
		service.record(7, UsageKind.QUERY, IP);

		verify(emails).sendServiceLimitReached(1500, LocalDate.of(2027, 1, 1));
	}

	/**
	 * Checks that a failure of the email does not fail the question, which was already
	 * answered.
	 */
	@Test
	void keepsTheQuestionWhenTheEmailFails() {
		when(users.getReferenceById(7L)).thenReturn(user);
		when(usage.countByKindAndCreatedAtGreaterThanEqual(UsageKind.QUERY, PERIOD_START)).thenReturn(1500L);
		when(limitMonths.markNotified(MONTH, NOW)).thenReturn(1);
		doThrow(new IllegalStateException("provider down")).when(emails).sendServiceLimitReached(anyInt(), any());

		assertThatNoException().isThrownBy(() -> service.record(7, UsageKind.QUERY, IP));

		verify(usage).save(any());
	}

	/**
	 * Checks the state of the limit of the service and its release.
	 */
	@Test
	void showsAndReleasesTheServiceLimit() {
		when(usage.countByKindAndCreatedAtGreaterThanEqual(UsageKind.QUERY, PERIOD_START)).thenReturn(1500L);
		UsagePeriod december = new UsagePeriod(MONTH, LocalDate.of(2027, 1, 1));
		assertThat(service.capacity()).isEqualTo(new QueryCapacity(december, 1500, 1500, ReleaseScope.NONE));

		ArgumentCaptor<QueryLimitMonth> saved = ArgumentCaptor.forClass(QueryLimitMonth.class);
		when(limitMonths.save(saved.capture())).thenAnswer(call -> call.getArgument(0));
		service.release(ReleaseScope.ALL, 1);

		assertThat(saved.getValue().getPeriodStart()).isEqualTo(MONTH);
		assertThat(saved.getValue().getReleaseScope()).isEqualTo(ReleaseScope.ALL);
		assertThat(saved.getValue().getReleasedBy()).isEqualTo(1L);
		assertThat(saved.getValue().getReleasedAt()).isEqualTo(NOW);
		assertThat(saved.getValue().getNotifiedAt()).isNull();

		QueryLimitMonth existing = new QueryLimitMonth(MONTH);
		existing.release(ReleaseScope.ALL, 1, NOW);
		when(limitMonths.findById(MONTH)).thenReturn(Optional.of(existing));
		assertThat(service.release(ReleaseScope.NONE, 1).release()).isEqualTo(ReleaseScope.NONE);
		assertThat(existing.getReleaseScope()).isEqualTo(ReleaseScope.NONE);
	}

	/**
	 * Checks the usage of the current period.
	 */
	@Test
	void showsTheUsageOfThePeriod() {
		when(usage.countByUserAndKindAndCreatedAtGreaterThanEqual(user, UsageKind.QUERY, PERIOD_START))
			.thenReturn(4L);
		when(usage.countByUserAndKindAndCreatedAtGreaterThanEqual(user, UsageKind.OTHER, PERIOD_START))
			.thenReturn(12L);

		assertThat(service.overview(7)).isEqualTo(new UsageOverview(
				new UsagePeriod(MONTH, LocalDate.of(2027, 1, 1)), 4, 30, 12, 100));
	}

}
