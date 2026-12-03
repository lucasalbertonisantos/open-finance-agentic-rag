package com.openfinance.assistant.model;

import com.openfinance.assistant.entity.ReleaseScope;

/**
 * Monthly limit of questions of the whole service in the current month.
 *
 * @param period current month
 * @param used questions of all users in the month
 * @param limit limit of questions of the service
 * @param release who can still ask after the limit
 */
public record QueryCapacity(UsagePeriod period, long used, int limit, ReleaseScope release) {

	/**
	 * Checks whether the limit was reached.
	 *
	 * @return {@code true} if the questions of the month reached the limit
	 */
	public boolean reached() {
		return used >= limit;
	}

	/**
	 * Checks whether a user is blocked: the limit was reached and was not released for it.
	 *
	 * @param admin whether the user is an administrator
	 * @return {@code true} if the user cannot ask
	 */
	public boolean blocks(boolean admin) {
		return reached() && release != ReleaseScope.ALL && !(admin && release == ReleaseScope.ADMIN);
	}

}
