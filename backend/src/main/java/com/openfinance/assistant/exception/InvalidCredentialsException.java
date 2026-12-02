package com.openfinance.assistant.exception;

/**
 * Wrong email or password, an invalid refresh token or an account that is not active.
 */
public class InvalidCredentialsException extends RuntimeException {

	/**
	 * Creates the exception.
	 *
	 * @param message description for the client
	 */
	public InvalidCredentialsException(String message) {
		super(message);
	}

}
