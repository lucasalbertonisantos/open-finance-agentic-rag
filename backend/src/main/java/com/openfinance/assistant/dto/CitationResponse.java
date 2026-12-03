package com.openfinance.assistant.dto;

import com.openfinance.assistant.model.AnswerCitation;

/**
 * A passage of a document that supports part of an answer.
 *
 * @param document code of the document
 * @param documentName name of the document
 * @param version version of the document
 * @param section section of the passage
 * @param citedText exact text the answer relies on
 */
public record CitationResponse(String document, String documentName, String version, String section,
		String citedText) {

	/**
	 * Creates the response from a citation.
	 *
	 * @param citation citation of the answer
	 * @return the response
	 */
	public static CitationResponse of(AnswerCitation citation) {
		return new CitationResponse(citation.passage().documentCode(), citation.passage().documentName(),
				citation.passage().version(), citation.passage().section(), citation.citedText());
	}

}
