package com.openfinance.assistant.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import com.openfinance.assistant.TestcontainersConfiguration;
import com.openfinance.assistant.entity.ApiUsage;
import com.openfinance.assistant.entity.AppUser;
import com.openfinance.assistant.entity.RefreshToken;
import com.openfinance.assistant.entity.TokenPurpose;
import com.openfinance.assistant.entity.UsageKind;
import com.openfinance.assistant.entity.UserStatus;
import com.openfinance.assistant.entity.UserToken;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

/**
 * Integration tests of the user tables, with PostgreSQL. The changes are rolled back.
 */
@Tag("integration")
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AppUserRepositoryTests {

	@Autowired
	private AppUserRepository users;

	@Autowired
	private UserTokenRepository tokens;

	@Autowired
	private RefreshTokenRepository refreshTokens;

	@Autowired
	private ApiUsageRepository usage;

	/**
	 * Checks that the removal takes only the users deleted before the moment, and that the
	 * database removes their tokens and usage with them.
	 */
	@Test
	void removesOldDeletedUsersWithTheirData() {
		Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
		AppUser old = deleted("old@example.com", now.minus(31, ChronoUnit.DAYS));
		AppUser recent = deleted("recent@example.com", now.minus(5, ChronoUnit.DAYS));
		tokens.save(new UserToken(old, TokenPurpose.DELETION, "a".repeat(64), "203.0.113.5", now));
		refreshTokens.save(new RefreshToken(old, "b".repeat(64), now));
		usage.save(new ApiUsage(old, UsageKind.QUERY, "203.0.113.5", "claude-haiku-5-5", 0.86, now));
		users.flush();

		int removed = users.deleteByDeletedAtBefore(now.minus(30, ChronoUnit.DAYS));

		assertThat(removed).isEqualTo(1);
		assertThat(users.findByEmail("old@example.com")).isEmpty();
		assertThat(users.findByEmail("recent@example.com")).isPresent();
		assertThat(tokens.count()).isZero();
		assertThat(refreshTokens.count()).isZero();
		assertThat(usage.count()).isZero();
		assertThat(recent.getId()).isNotNull();
	}

	/**
	 * Checks that the database keeps the emails unique.
	 */
	@Test
	void keepsTheEmailsUnique() {
		users.saveAndFlush(new AppUser("same@example.com", "Ana", LocalDate.of(1990, 5, 10)));

		assertThatThrownBy(() -> users.saveAndFlush(new AppUser("SAME@example.com", "Bia", LocalDate.of(1991, 1, 1))))
			.isInstanceOf(DataIntegrityViolationException.class);
	}

	/**
	 * Saves a deleted user.
	 *
	 * @param email email of the user
	 * @param deletedAt moment of the deletion
	 * @return the saved user
	 */
	private AppUser deleted(String email, Instant deletedAt) {
		AppUser user = new AppUser(email, "Ana", LocalDate.of(1990, 5, 10));
		user.setStatus(UserStatus.DELETED);
		user.setDeletedAt(deletedAt);
		return users.save(user);
	}

}
