package com.openfinance.assistant;

import java.time.Instant;
import java.time.LocalDate;

import com.openfinance.assistant.entity.AppUser;
import com.openfinance.assistant.entity.UserRole;
import com.openfinance.assistant.entity.UserStatus;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Users for unit tests, with the fields the database would fill.
 */
public final class UserFixtures {

	/** Registration of the users: periods start on day 15. */
	public static final Instant REGISTERED_AT = Instant.parse("2026-01-15T12:00:00Z");

	private UserFixtures() {
	}

	/**
	 * Creates a user named Ana, born on 1990-05-10.
	 *
	 * @param email email of the user
	 * @param status status of the user
	 * @param role role of the user
	 * @return the user, with id 7
	 */
	public static AppUser user(String email, UserStatus status, UserRole role) {
		AppUser user = new AppUser(email, "Ana", LocalDate.of(1990, 5, 10));
		ReflectionTestUtils.setField(user, "id", 7L);
		ReflectionTestUtils.setField(user, "createdAt", REGISTERED_AT);
		user.setStatus(status);
		user.setRole(role);
		return user;
	}

	/**
	 * Creates a user with the role {@code USER}.
	 *
	 * @param status status of the user
	 * @return the user, with id 7 and email ana@example.com
	 */
	public static AppUser user(UserStatus status) {
		return user("ana@example.com", status, UserRole.USER);
	}

}
