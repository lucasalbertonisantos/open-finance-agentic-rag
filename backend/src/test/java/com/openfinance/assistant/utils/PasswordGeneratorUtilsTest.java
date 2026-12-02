package com.openfinance.assistant.utils;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link PasswordGeneratorUtils}.
 */
class PasswordGeneratorUtilsTest {

	private final PasswordGeneratorUtils generator = new PasswordGeneratorUtils();

	/**
	 * Checks that every password has 20 characters, with at least one of each group and
	 * nothing outside them, and that the passwords do not repeat.
	 */
	@Test
	void generatesStrongPasswords() {
		Set<String> generated = new HashSet<>();
		for (int i = 0; i < 200; i++) {
			String password = generator.generate();
			assertThat(password).hasSize(PasswordGeneratorUtils.LENGTH);
			assertThat(countIn(password, PasswordGeneratorUtils.UPPER)).isPositive();
			assertThat(countIn(password, PasswordGeneratorUtils.LOWER)).isPositive();
			assertThat(countIn(password, PasswordGeneratorUtils.DIGITS)).isPositive();
			assertThat(countIn(password, PasswordGeneratorUtils.SYMBOLS)).isPositive();
			assertThat(countIn(password, PasswordGeneratorUtils.UPPER + PasswordGeneratorUtils.LOWER
					+ PasswordGeneratorUtils.DIGITS + PasswordGeneratorUtils.SYMBOLS))
				.isEqualTo(PasswordGeneratorUtils.LENGTH);
			generated.add(password);
		}

		assertThat(generated).hasSize(200);
	}

	/**
	 * Counts the characters of a password that belong to a group.
	 *
	 * @param password password
	 * @param group allowed characters
	 * @return how many characters of the password are in the group
	 */
	private static long countIn(String password, String group) {
		return password.chars().filter(c -> group.indexOf(c) >= 0).count();
	}

}
