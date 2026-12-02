package com.openfinance.assistant.controller;

import com.openfinance.assistant.dto.ErrorResponse;
import com.openfinance.assistant.exception.DocumentNotFoundException;
import com.openfinance.assistant.exception.IngestionException;
import com.openfinance.assistant.exception.InvalidDocumentStateException;
import com.openfinance.assistant.model.IngestionStep;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Turns errors into JSON responses with a clear status and message.
 */
@Slf4j
@RestControllerAdvice
public class ApiExceptionHandler {

	/**
	 * Answers 404 for an unknown document.
	 *
	 * @param ex error
	 * @return the error response
	 */
	@ExceptionHandler(DocumentNotFoundException.class)
	public ResponseEntity<ErrorResponse> notFound(DocumentNotFoundException ex) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND)
			.body(new ErrorResponse("DOCUMENT_NOT_FOUND", ex.getDocumentCode(), null, ex.getMessage()));
	}

	/**
	 * Answers 409 for an operation not allowed in the status of the document.
	 *
	 * @param ex error
	 * @return the error response
	 */
	@ExceptionHandler(InvalidDocumentStateException.class)
	public ResponseEntity<ErrorResponse> invalidState(InvalidDocumentStateException ex) {
		return ResponseEntity.status(HttpStatus.CONFLICT)
			.body(new ErrorResponse("INVALID_DOCUMENT_STATE", ex.getDocumentCode(), null, ex.getMessage()));
	}

	/**
	 * Answers 502 when the official source fails, and 500 for failures in the other steps.
	 *
	 * @param ex error
	 * @return the error response, with the step that failed
	 */
	@ExceptionHandler(IngestionException.class)
	public ResponseEntity<ErrorResponse> ingestionFailed(IngestionException ex) {
		log.error(ex.getMessage(), ex);
		HttpStatus status = ex.getStep() == IngestionStep.DOWNLOAD ? HttpStatus.BAD_GATEWAY
				: HttpStatus.INTERNAL_SERVER_ERROR;
		return ResponseEntity.status(status)
			.body(new ErrorResponse("INGESTION_FAILED", ex.getDocumentCode(), ex.getStep(), ex.getMessage()));
	}

}
