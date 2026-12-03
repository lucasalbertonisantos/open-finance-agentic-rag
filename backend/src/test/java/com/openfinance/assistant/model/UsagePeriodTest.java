package com.openfinance.assistant.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Unit tests for {@link UsagePeriod}.
 */
class UsagePeriodTest {

	/**
	 * Checks that the period is the calendar month of the day, including the first and last
	 * days, February of a leap year and the turn of the year.
	 *
	 * @param today day inside the period
	 * @param start expected first day
	 * @param end expected day of the renewal
	 */
	@ParameterizedTest
	@CsvSource({ "2026-12-02, 2026-12-01, 2027-01-01", "2026-12-01, 2026-12-01, 2027-01-01",
			"2026-12-31, 2026-12-01, 2027-01-01", "2028-02-29, 2028-02-01, 2028-03-01",
			"2027-01-15, 2027-01-01, 2027-02-01" })
	void isTheCalendarMonthOfTheDay(LocalDate today, LocalDate start, LocalDate end) {
		assertThat(UsagePeriod.containing(today)).isEqualTo(new UsagePeriod(start, end));
	}

	/**
	 * Checks that the period starts at midnight UTC.
	 */
	@Test
	void startsAtMidnightUtc() {
		assertThat(UsagePeriod.containing(LocalDate.of(2026, 12, 2)).startInstant())
			.isEqualTo(Instant.parse("2026-12-01T00:00:00Z"));
	}

}
