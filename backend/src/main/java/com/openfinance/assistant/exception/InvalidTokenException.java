package com.openfinance.assistant.exception;

/**
 * A token sent by email that does not exist, was used or has expired.
 */
public class InvalidTokenException extends RuntimeException {

	/**
	 * Creates the exception.
	 *
	 * @param message description for the client
	 */
	public InvalidTokenException(String message) {
		super(message);
	}

}
