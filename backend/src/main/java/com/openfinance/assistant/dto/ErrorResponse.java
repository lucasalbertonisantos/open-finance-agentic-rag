package com.openfinance.assistant.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.openfinance.assistant.model.IngestionStep;

/**
 * An error as returned by the API. Empty fields are left out.
 *
 * @param error kind of error, such as {@code DOCUMENT_NOT_FOUND}
 * @param document code of the document, for document errors; {@code null} otherwise
 * @param step step that failed, for ingestion errors; {@code null} otherwise
 * @param message description of the error
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(String error, String document, IngestionStep step, String message) {
}
