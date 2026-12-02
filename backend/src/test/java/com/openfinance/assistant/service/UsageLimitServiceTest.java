package com.openfinance.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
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
import com.openfinance.assistant.entity.UsageKind;
import com.openfinance.assistant.entity.UserRole;
import com.openfinance.assistant.entity.UserStatus;
import com.openfinance.assistant.exception.InvalidCredentialsException;
import com.openfinance.assistant.exception.UsageLimitExceededException;
import com.openfinance.assistant.model.UsageOverview;
import com.openfinance.assistant.model.UsagePeriod;
import com.openfinance.assistant.repository.ApiUsageRepository;
import com.openfinance.assistant.repository.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * Unit tests for {@link UsageLimitService}. The user registered on day 15, so on 2026-12-02
 * the period started on 2026-11-15.
 */
class UsageLimitServiceTest {

	private static final Instant NOW = Instant.parse("2026-12-02T10:00:00Z");

	private static final Instant PERIOD_START = Instant.parse("2026-11-15T00:00:00Z");

	private static final String IP = "203.0.113.5";

	private final AppUserRepository users = mock(AppUserRepository.class);

	private final ApiUsageRepository usage = mock(ApiUsageRepository.class);

	private final UsageLimitService service = new UsageLimitService(users, usage, new UsageProperties(30, 60, 100),
			Clock.fixed(NOW, ZoneOffset.UTC));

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
			.hasMessage("Monthly limit of 100 API calls reached; it renews on 2026-12-15");
	}

	/**
	 * Checks the limits of the questions: 30 per user and 60 per IP.
	 */
	@Test
	void limitsTheQuestionsPerUserAndPerIp() {
		when(usage.countByUserAndKindAndCreatedAtGreaterThanEqual(user, UsageKind.QUERY, PERIOD_START))
			.thenReturn(29L);
		when(usage.countByIpAndKindAndCreatedAtGreaterThanEqual(IP, UsageKind.QUERY, PERIOD_START)).thenReturn(59L);
		assertThat(service.checkQuery(7, IP)).isTrue();

		when(usage.countByIpAndKindAndCreatedAtGreaterThanEqual(IP, UsageKind.QUERY, PERIOD_START)).thenReturn(60L);
		assertThatThrownBy(() -> service.checkQuery(7, IP)).isInstanceOf(UsageLimitExceededException.class)
			.hasMessage("Monthly limit of 60 questions for users of this IP address reached; it renews on 2026-12-15");

		when(usage.countByUserAndKindAndCreatedAtGreaterThanEqual(user, UsageKind.QUERY, PERIOD_START))
			.thenReturn(30L);
		assertThatThrownBy(() -> service.checkQuery(7, IP)).isInstanceOf(UsageLimitExceededException.class)
			.hasMessage("Monthly limit of 30 questions reached; it renews on 2026-12-15");
	}

	/**
	 * Checks that administrators have no limits and are not counted.
	 */
	@Test
	void doesNotLimitAdministrators() {
		user.setRole(UserRole.ADMIN);

		assertThat(service.checkOther(7)).isFalse();
		assertThat(service.checkQuery(7, IP)).isFalse();
		verifyNoInteractions(usage);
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
	 * Checks that a call is recorded with its kind, IP and time.
	 */
	@Test
	void recordsACall() {
		when(users.getReferenceById(7L)).thenReturn(user);

		service.record(7, UsageKind.QUERY, IP);

		ArgumentCaptor<ApiUsage> saved = ArgumentCaptor.forClass(ApiUsage.class);
		verify(usage).save(saved.capture());
		assertThat(saved.getValue().getUser()).isSameAs(user);
		assertThat(saved.getValue().getKind()).isEqualTo(UsageKind.QUERY);
		assertThat(saved.getValue().getIp()).isEqualTo(IP);
		assertThat(saved.getValue().getCreatedAt()).isEqualTo(NOW);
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
				new UsagePeriod(LocalDate.of(2026, 11, 15), LocalDate.of(2026, 12, 15)), 4, 30, 12, 100));
	}

}
