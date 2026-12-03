package com.openfinance.assistant.entity;

import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * State of the monthly limit of questions of the whole service in one month: whether the
 * administrator was told it was reached, and who can still ask.
 */
@Entity
@Table(name = "query_limit_month")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class QueryLimitMonth {

	/** First day of the month (UTC). */
	@Id
	private LocalDate periodStart;

	/** When the administrator was told the limit was reached, or {@code null}. */
	private Instant notifiedAt;

	@Enumerated(EnumType.STRING)
	private ReleaseScope releaseScope;

	private Instant releasedAt;

	/** Id of the administrator that changed the release, or {@code null}. */
	private Long releasedBy;

	/**
	 * Creates the state of a month, with nothing released.
	 *
	 * @param periodStart first day of the month
	 */
	public QueryLimitMonth(LocalDate periodStart) {
		this.periodStart = periodStart;
		this.releaseScope = ReleaseScope.NONE;
	}

	/**
	 * Changes who can ask after the limit.
	 *
	 * @param scope who can ask
	 * @param adminId id of the administrator
	 * @param now time of the change
	 */
	public void release(ReleaseScope scope, long adminId, Instant now) {
		this.releaseScope = scope;
		this.releasedBy = adminId;
		this.releasedAt = now;
	}

}
