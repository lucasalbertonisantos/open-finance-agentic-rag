package com.openfinance.assistant.exception;

/**
 * A model that is not in the allowed list was chosen.
 */
public class UnsupportedModelException extends RuntimeException {

	/**
	 * Creates the exception.
	 *
	 * @param message description for the client
	 */
	public UnsupportedModelException(String message) {
		super(message);
	}

}
