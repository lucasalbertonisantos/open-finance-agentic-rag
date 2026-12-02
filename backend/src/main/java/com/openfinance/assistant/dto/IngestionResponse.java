package com.openfinance.assistant.dto;

import com.openfinance.assistant.model.IngestionOutcome;
import com.openfinance.assistant.model.IngestionReport;

/**
 * Result of an ingestion as returned by the API.
 *
 * @param code code of the document
 * @param outcome what happened to the text of the document
 * @param savedChunks number of chunks saved
 */
public record IngestionResponse(String code, IngestionOutcome outcome, int savedChunks) {

	/**
	 * Builds the response from the result of an ingestion.
	 *
	 * @param report result of the ingestion
	 * @return the response
	 */
	public static IngestionResponse from(IngestionReport report) {
		return new IngestionResponse(report.documentCode(), report.outcome(), report.savedChunks());
	}

}
