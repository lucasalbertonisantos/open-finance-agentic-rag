package com.openfinance.assistant.exception;

/**
 * The monthly limit of API calls was reached.
 */
public class UsageLimitExceededException extends RuntimeException {

	/**
	 * Creates the exception.
	 *
	 * @param message description for the client
	 */
	public UsageLimitExceededException(String message) {
		super(message);
	}

}
