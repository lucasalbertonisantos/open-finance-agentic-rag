package com.openfinance.assistant.dto;

import java.time.LocalDate;

import com.openfinance.assistant.entity.ReleaseScope;
import com.openfinance.assistant.model.QueryCapacity;

/**
 * Monthly limit of questions of the whole service.
 *
 * @param periodStart first day of the month
 * @param renewsOn day the limit renews
 * @param used questions of all users in the month
 * @param limit limit of questions of the service
 * @param release who can still ask after the limit
 * @param blockedForUsers whether users cannot ask now
 * @param blockedForAdmins whether administrators cannot ask now
 */
public record QueryCapacityResponse(LocalDate periodStart, LocalDate renewsOn, long used, int limit,
		ReleaseScope release, boolean blockedForUsers, boolean blockedForAdmins) {

	/**
	 * Creates the response from the limit of the service.
	 *
	 * @param capacity limit of the service
	 * @return the response
	 */
	public static QueryCapacityResponse of(QueryCapacity capacity) {
		return new QueryCapacityResponse(capacity.period().start(), capacity.period().end(), capacity.used(),
				capacity.limit(), capacity.release(), capacity.blocks(false), capacity.blocks(true));
	}

}
