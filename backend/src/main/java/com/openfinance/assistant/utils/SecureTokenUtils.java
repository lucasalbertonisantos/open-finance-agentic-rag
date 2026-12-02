package com.openfinance.assistant.utils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

import org.springframework.stereotype.Component;

/**
 * Generates random tokens and their SHA-256. Only the SHA-256 is stored, so a copy of the
 * database does not give valid tokens. A plain SHA-256 is enough because the tokens are random
 * with 256 bits, unlike passwords.
 */
@Component
public class SecureTokenUtils {

	private static final int TOKEN_BYTES = 32;

	private final SecureRandom random = new SecureRandom();

	/**
	 * Generates a token with 256 random bits, in Base64 for URLs (43 characters).
	 *
	 * @return the token
	 */
	public String generate() {
		byte[] bytes = new byte[TOKEN_BYTES];
		random.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	/**
	 * Calculates the SHA-256 of a token.
	 *
	 * @param token token
	 * @return the SHA-256 in lower case hexadecimal
	 */
	public String hash(String token) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		}
		catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("SHA-256 is not available", ex);
		}
	}

}
