package com.openfinance.assistant.model;

/**
 * How the passages of a question are found.
 */
public enum SearchMode {

	/** Only by the closeness of the embeddings (cosine distance). */
	VECTOR,

	/**
	 * By the embeddings and by the words of the question, the two lists combined by Reciprocal
	 * Rank Fusion.
	 */
	HYBRID

}
