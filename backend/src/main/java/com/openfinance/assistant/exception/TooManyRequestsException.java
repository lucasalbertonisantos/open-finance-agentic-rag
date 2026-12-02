package com.openfinance.assistant.exception;

/**
 * Too many tokens asked for in a short time.
 */
public class TooManyRequestsException extends RuntimeException {

	/**
	 * Creates the exception.
	 *
	 * @param message description for the client
	 */
	public TooManyRequestsException(String message) {
		super(message);
	}

}
