package com.openfinance.assistant.exception;

/**
 * A user that is not an administrator tried to choose the model.
 */
public class ModelChoiceForbiddenException extends RuntimeException {

	/**
	 * Creates the exception.
	 *
	 * @param message description for the client
	 */
	public ModelChoiceForbiddenException(String message) {
		super(message);
	}

}
