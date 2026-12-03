package com.openfinance.assistant.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;

import com.openfinance.assistant.TestcontainersConfiguration;
import com.openfinance.assistant.entity.AppUser;
import com.openfinance.assistant.entity.QueryLimitMonth;
import com.openfinance.assistant.entity.ReleaseScope;
import com.openfinance.assistant.entity.UserRole;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

/**
 * Integration tests of the monthly state of the limit of the service, with PostgreSQL. The
 * changes are rolled back.
 */
@Tag("integration")
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class QueryLimitMonthRepositoryTests {

	private static final Instant NOW = Instant.parse("2026-12-20T10:00:00Z");

	@Autowired
	private QueryLimitMonthRepository limitMonths;

	@Autowired
	private AppUserRepository users;

	/**
	 * Checks that a month is marked as notified only once.
	 */
	@Test
	void marksTheNotificationOnce() {
		LocalDate month = LocalDate.of(2026, 12, 1);

		assertThat(limitMonths.markNotified(month, NOW)).isEqualTo(1);
		assertThat(limitMonths.markNotified(month, NOW.plusSeconds(60))).isZero();
		assertThat(limitMonths.findById(month)).get()
			.extracting(QueryLimitMonth::getNotifiedAt, QueryLimitMonth::getReleaseScope)
			.containsExactly(NOW, ReleaseScope.NONE);
	}

	/**
	 * Checks that a month released before the limit is still notified, keeping the release.
	 */
	@Test
	void notifiesAMonthReleasedBefore() {
		AppUser admin = new AppUser("admin-release@example.com", "Admin", LocalDate.of(1980, 1, 1));
		admin.setRole(UserRole.ADMIN);
		users.saveAndFlush(admin);
		LocalDate month = LocalDate.of(2027, 1, 1);
		QueryLimitMonth state = new QueryLimitMonth(month);
		state.release(ReleaseScope.ADMIN, admin.getId(), NOW);
		limitMonths.saveAndFlush(state);

		assertThat(limitMonths.markNotified(month, NOW)).isEqualTo(1);
		assertThat(limitMonths.markNotified(month, NOW)).isZero();
	}

}
