package com.openfinance.assistant.model;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

/**
 * A monthly usage period: a calendar month in UTC. The counters of every user renew on the
 * first day of each month.
 *
 * @param start first day of the month
 * @param end first day of the next month, when the counters renew
 */
public record UsagePeriod(LocalDate start, LocalDate end) {

	/**
	 * Finds the period that contains a day.
	 *
	 * @param today day inside the period
	 * @return the calendar month of the day
	 */
	public static UsagePeriod containing(LocalDate today) {
		LocalDate start = today.withDayOfMonth(1);
		return new UsagePeriod(start, start.plusMonths(1));
	}

	/**
	 * Gives the start of the period as an instant, at midnight UTC.
	 *
	 * @return the instant the period starts
	 */
	public Instant startInstant() {
		return start.atStartOfDay(ZoneOffset.UTC).toInstant();
	}

}
