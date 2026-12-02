package com.openfinance.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import com.openfinance.assistant.config.UserProperties;
import com.openfinance.assistant.repository.AppUserRepository;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link UserPurgeScheduler}.
 */
class UserPurgeSchedulerTest {

	private static final Instant NOW = Instant.parse("2026-12-02T03:30:00Z");

	private final AppUserRepository users = mock(AppUserRepository.class);

	private final UserPurgeScheduler scheduler = new UserPurgeScheduler(users,
			new UserProperties(Duration.ofMinutes(30), 18, 3, 10, Duration.ofDays(30), ""),
			Clock.fixed(NOW, ZoneOffset.UTC));

	/**
	 * Checks that the accounts deleted more than 30 days ago are removed.
	 */
	@Test
	void removesTheAccountsDeletedBeforeTheRetention() {
		Instant cutoff = Instant.parse("2026-11-02T03:30:00Z");
		when(users.deleteByDeletedAtBefore(cutoff)).thenReturn(2);

		assertThat(scheduler.purge()).isEqualTo(2);
		scheduler.purgeAll();

		verify(users, times(2)).deleteByDeletedAtBefore(cutoff);
	}

}
