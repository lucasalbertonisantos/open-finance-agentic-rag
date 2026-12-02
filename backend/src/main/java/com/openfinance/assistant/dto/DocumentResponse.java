package com.openfinance.assistant.dto;

import java.time.Instant;
import java.time.LocalDate;

import com.openfinance.assistant.entity.Document;
import com.openfinance.assistant.entity.DocumentStatus;
import com.openfinance.assistant.model.DocumentOverview;

/**
 * A document as returned by the API.
 *
 * @param code code of the document
 * @param name name used in citations
 * @param status stage of its life cycle
 * @param version version of the source
 * @param publishedAt original publication
 * @param amendedAt publication of the latest amendment, if any
 * @param effectiveAt date the version became mandatory, if confirmed
 * @param lastCheckedAt last check of the source, if any
 * @param chunks number of saved chunks
 */
public record DocumentResponse(String code, String name, DocumentStatus status, String version, LocalDate publishedAt,
		LocalDate amendedAt, LocalDate effectiveAt, Instant lastCheckedAt, long chunks) {

	/**
	 * Builds the response from a document and the number of its chunks.
	 *
	 * @param overview document and number of chunks
	 * @return the response
	 */
	public static DocumentResponse from(DocumentOverview overview) {
		Document document = overview.document();
		return new DocumentResponse(document.getCode(), document.getName(), document.getStatus(),
				document.getVersion(), document.getPublishedAt(), document.getAmendedAt(), document.getEffectiveAt(),
				document.getLastCheckedAt(), overview.chunkCount());
	}

}
