package com.openfinance.assistant.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link UsagePeriod}.
 */
class UsagePeriodTest {

	/**
	 * Checks the period for registrations on several days, including days missing in short
	 * months and the turn of the year.
	 *
	 * @param registeredOn day of the registration
	 * @param today day inside the period
	 * @param start expected first day
	 * @param end expected day of the renewal
	 */
	@ParameterizedTest
	@CsvSource({ "2026-01-15, 2026-12-02, 2026-11-15, 2026-12-15", "2026-01-15, 2026-12-15, 2026-12-15, 2027-01-15",
			"2026-01-15, 2026-12-14, 2026-11-15, 2026-12-15", "2026-01-31, 2027-02-10, 2027-01-31, 2027-02-28",
			"2026-01-31, 2027-02-28, 2027-02-28, 2027-03-31", "2026-01-31, 2027-03-30, 2027-02-28, 2027-03-31",
			"2026-01-30, 2028-03-01, 2028-02-29, 2028-03-30", "2026-12-20, 2027-01-05, 2026-12-20, 2027-01-20",
			"2026-12-02, 2026-12-02, 2026-12-02, 2027-01-02" })
	void findsThePeriodThatContainsTheDay(LocalDate registeredOn, LocalDate today, LocalDate start, LocalDate end) {
		assertThat(UsagePeriod.containing(registeredOn, today)).isEqualTo(new UsagePeriod(start, end));
	}

	/**
	 * Checks that the period starts at midnight UTC.
	 */
	@Test
	void startsAtMidnightUtc() {
		UsagePeriod period = new UsagePeriod(LocalDate.of(2026, 11, 15), LocalDate.of(2026, 12, 15));

		assertThat(period.startInstant()).isEqualTo(Instant.parse("2026-11-15T00:00:00Z"));
	}

}
