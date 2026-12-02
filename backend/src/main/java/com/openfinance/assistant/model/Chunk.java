package com.openfinance.assistant.model;

/**
 * A passage of a document, with the origin needed to cite it.
 *
 * @param document name of the document the passage comes from
 * @param section part of the document, such as {@code Art. 1º}
 * @param text content of the passage
 */
public record Chunk(String document, String section, String text) {

	/**
	 * Returns the text given to the embedding model: the document and the label on the first
	 * line, so the embedding also knows where the passage comes from, followed by the text.
	 *
	 * @return the text to embed, such as {@code Resolução Conjunta nº 1/2020 - Art. 38}
	 * followed by the passage
	 */
	public String embeddingText() {
		return embeddingText(context(document, section), text);
	}

	/**
	 * Builds the first line of the embedded text.
	 *
	 * @param document name of the document
	 * @param section label of the chunk
	 * @return the context line, such as {@code Resolução Conjunta nº 1/2020 - Art. 38}
	 */
	public static String context(String document, String section) {
		return document + " - " + section;
	}

	/**
	 * Builds the text given to the embedding model.
	 *
	 * @param context context line built by {@link #context(String, String)}
	 * @param text text of the chunk
	 * @return the context line followed by the text
	 */
	public static String embeddingText(String context, String text) {
		return context + "\n" + text;
	}

}
