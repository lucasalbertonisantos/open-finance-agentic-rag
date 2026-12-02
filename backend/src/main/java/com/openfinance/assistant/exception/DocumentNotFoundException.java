package com.openfinance.assistant.exception;

import lombok.Getter;

/**
 * No document is registered with the given code.
 */
@Getter
public class DocumentNotFoundException extends RuntimeException {

	/** Code that was not found. */
	private final String documentCode;

	/**
	 * Creates the exception.
	 *
	 * @param documentCode code that was not found
	 */
	public DocumentNotFoundException(String documentCode) {
		super("Unknown document code: " + documentCode);
		this.documentCode = documentCode;
	}

}
