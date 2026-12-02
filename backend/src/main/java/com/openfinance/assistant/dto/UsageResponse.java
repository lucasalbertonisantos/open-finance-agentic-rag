package com.openfinance.assistant.dto;

import java.time.LocalDate;

import com.openfinance.assistant.model.UsageOverview;

/**
 * Usage of the current period.
 *
 * @param periodStart first day of the period
 * @param renewsOn day the counters renew
 * @param queries questions to the model in the period
 * @param queryLimit limit of questions
 * @param otherCalls calls to the other APIs in the period
 * @param otherLimit limit of calls to the other APIs
 */
public record UsageResponse(LocalDate periodStart, LocalDate renewsOn, long queries, int queryLimit, long otherCalls,
		int otherLimit) {

	/**
	 * Creates the response from the usage.
	 *
	 * @param overview usage of the period
	 * @return the response
	 */
	public static UsageResponse of(UsageOverview overview) {
		return new UsageResponse(overview.period().start(), overview.period().end(), overview.queries(),
				overview.queryLimit(), overview.otherCalls(), overview.otherLimit());
	}

}
