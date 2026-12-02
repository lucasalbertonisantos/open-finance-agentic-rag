package com.openfinance.assistant.exception;

import com.openfinance.assistant.model.IngestionStep;
import lombok.Getter;

/**
 * The ingestion of a document failed. The message says which document, in which step and
 * why; the original error is kept as the cause.
 */
@Getter
public class IngestionException extends RuntimeException {

	/** Code of the document, such as {@code RES_CONJ_1}. */
	private final String documentCode;

	/** Step that failed. */
	private final IngestionStep step;

	/**
	 * Creates the exception.
	 *
	 * @param documentCode code of the document
	 * @param step step that failed
	 * @param cause original error
	 */
	public IngestionException(String documentCode, IngestionStep step, Throwable cause) {
		super("Ingestion of " + documentCode + " failed at step " + step + " (" + step.getDescription() + "): "
				+ cause.getMessage(), cause);
		this.documentCode = documentCode;
		this.step = step;
	}

}
