package com.openfinance.assistant.exception;

/**
 * Data of a user that breaks a rule, such as a minimum age.
 */
public class InvalidUserDataException extends RuntimeException {

	/**
	 * Creates the exception.
	 *
	 * @param message description for the client
	 */
	public InvalidUserDataException(String message) {
		super(message);
	}

}
