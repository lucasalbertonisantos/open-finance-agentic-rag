package com.openfinance.assistant.exception;

/**
 * The monthly limit of questions of the whole service was reached.
 */
public class ServiceLimitReachedException extends RuntimeException {

	/**
	 * Creates the exception.
	 *
	 * @param message description for the client
	 */
	public ServiceLimitReachedException(String message) {
		super(message);
	}

}
