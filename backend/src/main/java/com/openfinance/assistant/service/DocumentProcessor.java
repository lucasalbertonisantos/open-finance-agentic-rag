package com.openfinance.assistant.service;

import java.util.List;

import com.openfinance.assistant.model.Chunk;

/**
 * Turns the content of one covered document into text and chunks. Each document has its
 * own implementation, selected by the code registered in the document table.
 */
public interface DocumentProcessor {

	/**
	 * Returns the code of the document this implementation handles.
	 *
	 * @return the code registered in the document table, such as {@code RES_CONJ_1}
	 */
	String code();

	/**
	 * Extracts the text of the document, without content that is not part of it, such as
	 * page headers and footers.
	 *
	 * @param content content of the downloaded file
	 * @return the text of the document
	 */
	String extractText(byte[] content);

	/**
	 * Splits the text of the document into chunks.
	 *
	 * @param text text returned by {@link #extractText(byte[])}
	 * @return the chunks in document order
	 */
	List<Chunk> chunk(String text);

}
