package com.openfinance.assistant.utils;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Component;

/**
 * Generates strong passwords: 20 random characters with upper and lower case letters, digits
 * and symbols, at least one of each. Characters easy to confuse, such as {@code O} and
 * {@code 0}, are left out.
 */
@Component
public class PasswordGeneratorUtils {

	/** Length of the passwords. */
	public static final int LENGTH = 20;

	static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";

	static final String LOWER = "abcdefghijkmnopqrstuvwxyz";

	static final String DIGITS = "23456789";

	static final String SYMBOLS = "!@#$%&*-_=+?";

	private static final String ALL = UPPER + LOWER + DIGITS + SYMBOLS;

	private final SecureRandom random = new SecureRandom();

	/**
	 * Generates a password.
	 *
	 * @return the password
	 */
	public String generate() {
		List<Character> characters = new ArrayList<>(LENGTH);
		for (String group : List.of(UPPER, LOWER, DIGITS, SYMBOLS)) {
			characters.add(pick(group));
		}
		while (characters.size() < LENGTH) {
			characters.add(pick(ALL));
		}
		Collections.shuffle(characters, random);
		StringBuilder password = new StringBuilder(LENGTH);
		characters.forEach(password::append);
		return password.toString();
	}

	/**
	 * Picks a random character of a group.
	 *
	 * @param group characters to pick from
	 * @return the character
	 */
	private char pick(String group) {
		return group.charAt(random.nextInt(group.length()));
	}

}
