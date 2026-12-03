package com.openfinance.assistant.exception;

/**
 * The model declined to answer a question.
 */
public class AnswerRefusedException extends RuntimeException {

	/**
	 * Creates the exception.
	 *
	 * @param message description for the client
	 */
	public AnswerRefusedException(String message) {
		super(message);
	}

}
