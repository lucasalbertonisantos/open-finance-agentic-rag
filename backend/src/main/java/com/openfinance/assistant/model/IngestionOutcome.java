package com.openfinance.assistant.model;

/**
 * What happened when the content of a document was ingested.
 */
public enum IngestionOutcome {

	/** The document had no text yet; its text and hash were stored. */
	STORED,

	/** The file is the same as the stored one; nothing changed. */
	UNCHANGED,

	/** The file changed but its text did not, so only the hash was updated. */
	FILE_REGENERATED,

	/** The text changed; the document was moved to review and the stored text was kept. */
	CONTENT_CHANGED

}
