package com.openfinance.assistant.model;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;

/**
 * A monthly usage period. Periods start on the day of the month the user registered; in
 * months without that day (such as the 31st in April), on the last day of the month.
 *
 * @param start first day of the period
 * @param end first day of the next period, when the counters renew
 */
public record UsagePeriod(LocalDate start, LocalDate end) {

	/**
	 * Finds the period that contains a day.
	 *
	 * @param registeredOn day the user registered
	 * @param today day inside the period
	 * @return the period
	 */
	public static UsagePeriod containing(LocalDate registeredOn, LocalDate today) {
		int day = registeredOn.getDayOfMonth();
		YearMonth month = YearMonth.from(today);
		LocalDate start = startIn(month, day);
		if (start.isAfter(today)) {
			start = startIn(month.minusMonths(1), day);
		}
		return new UsagePeriod(start, startIn(YearMonth.from(start).plusMonths(1), day));
	}

	/**
	 * Gives the start of the period as an instant, at midnight UTC.
	 *
	 * @return the instant the period starts
	 */
	public Instant startInstant() {
		return start.atStartOfDay(ZoneOffset.UTC).toInstant();
	}

	/**
	 * Gives the day a period starts in a month.
	 *
	 * @param month month of the period
	 * @param day day of the registration
	 * @return the day, or the last day of the month if it is shorter
	 */
	private static LocalDate startIn(YearMonth month, int day) {
		return month.atDay(Math.min(day, month.lengthOfMonth()));
	}

}
