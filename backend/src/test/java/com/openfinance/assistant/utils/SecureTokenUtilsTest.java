package com.openfinance.assistant.utils;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link SecureTokenUtils}.
 */
class SecureTokenUtilsTest {

	private final SecureTokenUtils tokens = new SecureTokenUtils();

	/**
	 * Checks that the tokens have 43 URL-safe characters and do not repeat.
	 */
	@Test
	void generatesDifferentUrlSafeTokens() {
		Set<String> generated = new HashSet<>();
		for (int i = 0; i < 100; i++) {
			String token = tokens.generate();
			assertThat(token).hasSize(43);
			assertThat(token.chars().allMatch(c -> Character.isLetterOrDigit(c) || c == '-' || c == '_')).isTrue();
			generated.add(token);
		}

		assertThat(generated).hasSize(100);
	}

	/**
	 * Checks the hash against the known SHA-256 of "abc".
	 */
	@Test
	void hashesWithSha256() {
		assertThat(tokens.hash("abc")).isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
	}

}
