package com.openfinance.assistant.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Steps of the ingestion of a document, in the order they run.
 */
@Getter
@RequiredArgsConstructor
public enum IngestionStep {

	/** Finds the document in the document table. */
	FIND_DOCUMENT("finding the document"),

	/** Downloads the file from the official source. */
	DOWNLOAD("downloading the file"),

	/** Extracts the text, compares it with the stored one and stores it. */
	EXTRACT_TEXT("extracting and storing the text"),

	/** Splits the text into chunks, such as articles, items or operations. */
	CHUNK("splitting the text into chunks"),

	/** Splits the chunks that are longer than the token limit. */
	SPLIT("splitting long chunks"),

	/** Calculates the embedding of each chunk. */
	EMBED("calculating the embeddings"),

	/** Replaces the chunks of the document in the database. */
	SAVE("saving the chunks");

	/** What the step does, used in error messages. */
	private final String description;

}
