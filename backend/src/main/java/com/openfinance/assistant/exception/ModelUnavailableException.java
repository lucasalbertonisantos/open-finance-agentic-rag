package com.openfinance.assistant.exception;

/**
 * The model could not answer: the provider failed, refused the request or was not reachable.
 */
public class ModelUnavailableException extends RuntimeException {

	/** Whether trying again later may work, such as when the provider is overloaded. */
	private final boolean temporary;

	/**
	 * Creates the exception.
	 *
	 * @param message description for the client
	 * @param temporary whether trying again later may work
	 * @param cause error of the provider
	 */
	public ModelUnavailableException(String message, boolean temporary, Throwable cause) {
		super(message, cause);
		this.temporary = temporary;
	}

	/**
	 * Tells whether trying again later may work.
	 *
	 * @return {@code true} for overload, rate limit, server and connection errors
	 */
	public boolean isTemporary() {
		return temporary;
	}

}
