package com.openfinance.assistant.controller;

import java.util.stream.Collectors;

import com.openfinance.assistant.dto.ErrorResponse;
import com.openfinance.assistant.exception.DocumentNotFoundException;
import com.openfinance.assistant.exception.IngestionException;
import com.openfinance.assistant.exception.InvalidCredentialsException;
import com.openfinance.assistant.exception.InvalidDocumentStateException;
import com.openfinance.assistant.exception.InvalidTokenException;
import com.openfinance.assistant.exception.InvalidUserDataException;
import com.openfinance.assistant.exception.ServiceLimitReachedException;
import com.openfinance.assistant.exception.TooManyRequestsException;
import com.openfinance.assistant.exception.UsageLimitExceededException;
import com.openfinance.assistant.model.IngestionStep;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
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

	/**
	 * Answers 400 for a request body that breaks a validation, listing the fields.
	 *
	 * @param ex error
	 * @return the error response
	 */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ErrorResponse> invalidRequest(MethodArgumentNotValidException ex) {
		String fields = ex.getBindingResult()
			.getFieldErrors()
			.stream()
			.map(error -> error.getField() + ": " + error.getDefaultMessage())
			.sorted()
			.collect(Collectors.joining("; "));
		return error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", fields);
	}

	/**
	 * Answers 400 for user data that breaks a rule.
	 *
	 * @param ex error
	 * @return the error response
	 */
	@ExceptionHandler(InvalidUserDataException.class)
	public ResponseEntity<ErrorResponse> invalidUserData(InvalidUserDataException ex) {
		return error(HttpStatus.BAD_REQUEST, "INVALID_USER_DATA", ex.getMessage());
	}

	/**
	 * Answers 400 for a code that is not valid.
	 *
	 * @param ex error
	 * @return the error response
	 */
	@ExceptionHandler(InvalidTokenException.class)
	public ResponseEntity<ErrorResponse> invalidToken(InvalidTokenException ex) {
		return error(HttpStatus.BAD_REQUEST, "INVALID_TOKEN", ex.getMessage());
	}

	/**
	 * Answers 401 for wrong credentials or an account that is not active.
	 *
	 * @param ex error
	 * @return the error response
	 */
	@ExceptionHandler(InvalidCredentialsException.class)
	public ResponseEntity<ErrorResponse> invalidCredentials(InvalidCredentialsException ex) {
		return error(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", ex.getMessage());
	}

	/**
	 * Answers 429 when too many codes were asked for.
	 *
	 * @param ex error
	 * @return the error response
	 */
	@ExceptionHandler(TooManyRequestsException.class)
	public ResponseEntity<ErrorResponse> tooManyRequests(TooManyRequestsException ex) {
		return error(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_REQUESTS", ex.getMessage());
	}

	/**
	 * Answers 429 when the monthly limit was reached.
	 *
	 * @param ex error
	 * @return the error response
	 */
	@ExceptionHandler(UsageLimitExceededException.class)
	public ResponseEntity<ErrorResponse> usageLimitExceeded(UsageLimitExceededException ex) {
		return error(HttpStatus.TOO_MANY_REQUESTS, "USAGE_LIMIT_EXCEEDED", ex.getMessage());
	}

	/**
	 * Answers 503 when the service reached its monthly limit of questions.
	 *
	 * @param ex error
	 * @return the error response
	 */
	@ExceptionHandler(ServiceLimitReachedException.class)
	public ResponseEntity<ErrorResponse> serviceLimitReached(ServiceLimitReachedException ex) {
		return error(HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_LIMIT_REACHED", ex.getMessage());
	}

	/**
	 * Creates an error response that is not about a document.
	 *
	 * @param status HTTP status
	 * @param error kind of error
	 * @param message description of the error
	 * @return the error response
	 */
	private static ResponseEntity<ErrorResponse> error(HttpStatus status, String error, String message) {
		return ResponseEntity.status(status).body(new ErrorResponse(error, null, null, message));
	}

}
