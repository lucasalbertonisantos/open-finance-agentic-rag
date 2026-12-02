package com.openfinance.assistant.service;

import java.time.Clock;

import com.openfinance.assistant.config.UserProperties;
import com.openfinance.assistant.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Removes for good, on a schedule set by {@code openfinance.users.purge-cron} (UTC), the
 * accounts deleted more than the retention period ago, with their tokens and usage.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserPurgeScheduler {

	private final AppUserRepository users;

	private final UserProperties properties;

	private final Clock clock;

	/**
	 * Runs the scheduled removal.
	 */
	@Scheduled(cron = "${openfinance.users.purge-cron}", zone = "UTC")
	public void purgeAll() {
		purge();
	}

	/**
	 * Removes the accounts deleted before the retention period.
	 *
	 * @return the number of removed accounts
	 */
	public int purge() {
		int removed = users.deleteByDeletedAtBefore(clock.instant().minus(properties.retentionAfterDeletion()));
		log.info("Removed {} deleted accounts for good", removed);
		return removed;
	}

}
