package com.openfinance.assistant.model;

/**
 * Result of the ingestion of a document.
 *
 * @param documentCode code of the document
 * @param outcome what happened to the text of the document
 * @param savedChunks number of chunks saved; 0 when the chunks were kept because the text did
 * not change, or because the document moved to review
 */
public record IngestionReport(String documentCode, IngestionOutcome outcome, int savedChunks) {
}
