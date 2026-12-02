package com.openfinance.assistant.exception;

import lombok.Getter;

/**
 * The operation is not allowed in the current status of the document.
 */
@Getter
public class InvalidDocumentStateException extends RuntimeException {

	/** Code of the document. */
	private final String documentCode;

	/**
	 * Creates the exception.
	 *
	 * @param documentCode code of the document
	 * @param reason why the operation is not allowed
	 */
	public InvalidDocumentStateException(String documentCode, String reason) {
		super("Document " + documentCode + ": " + reason);
		this.documentCode = documentCode;
	}

}
