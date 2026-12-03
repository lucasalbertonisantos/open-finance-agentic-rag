package com.openfinance.assistant.exception;

/**
 * An email could not be sent. The action that needed it is undone, so it can be tried again.
 */
public class EmailDeliveryException extends RuntimeException {

	/**
	 * Creates the exception.
	 *
	 * @param message description for the client
	 * @param cause error of the mail server
	 */
	public EmailDeliveryException(String message, Throwable cause) {
		super(message, cause);
	}

}
