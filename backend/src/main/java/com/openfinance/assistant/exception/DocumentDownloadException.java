package com.openfinance.assistant.exception;

import lombok.Getter;

/**
 * The content of a document could not be downloaded.
 */
@Getter
public class DocumentDownloadException extends RuntimeException {

	/**
	 * {@code true} if the source answered 404 or 410, which suggests it no longer exists;
	 * {@code false} for temporary problems, such as timeouts or server errors.
	 */
	private final boolean notFound;

	/**
	 * Creates the exception.
	 *
	 * @param message description of the problem
	 * @param notFound whether the source answered 404 or 410
	 * @param cause original error, or {@code null}
	 */
	public DocumentDownloadException(String message, boolean notFound, Throwable cause) {
		super(message, cause);
		this.notFound = notFound;
	}

}
