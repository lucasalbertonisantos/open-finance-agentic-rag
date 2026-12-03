package com.openfinance.assistant.repository;

import java.time.Instant;
import java.time.LocalDate;

import com.openfinance.assistant.entity.QueryLimitMonth;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Access to the monthly state of the limit of questions of the service.
 */
public interface QueryLimitMonthRepository extends JpaRepository<QueryLimitMonth, LocalDate> {

	/**
	 * Marks a month as notified, only if it was not yet. The database decides, so two requests
	 * at the same time cannot both send the email.
	 *
	 * @param periodStart first day of the month
	 * @param now time of the notification
	 * @return 1 if this call marked the month, 0 if it was already marked
	 */
	@Modifying
	@Query(value = """
			INSERT INTO query_limit_month (period_start, notified_at) VALUES (:periodStart, :now)
			ON CONFLICT (period_start) DO UPDATE SET notified_at = EXCLUDED.notified_at
			WHERE query_limit_month.notified_at IS NULL
			""", nativeQuery = true)
	int markNotified(@Param("periodStart") LocalDate periodStart, @Param("now") Instant now);

}
