package com.openfinance.assistant.dto;

import com.openfinance.assistant.model.IngestionStep;

/**
 * An error as returned by the API.
 *
 * @param error kind of error, such as {@code DOCUMENT_NOT_FOUND}
 * @param document code of the document
 * @param step step that failed, for ingestion errors; {@code null} otherwise
 * @param message description of the error
 */
public record ErrorResponse(String error, String document, IngestionStep step, String message) {
}
