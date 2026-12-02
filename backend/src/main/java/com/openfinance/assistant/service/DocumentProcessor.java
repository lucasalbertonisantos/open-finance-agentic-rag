package com.openfinance.assistant.service;

import java.util.List;

import com.openfinance.assistant.model.Chunk;

/**
 * Turns the content of one covered document into chunks. Each document has its own
 * implementation, selected by the code registered in the document table.
 */
public interface DocumentProcessor {

	/**
	 * Returns the code of the document this implementation handles.
	 *
	 * @return the code registered in the document table, such as {@code RES_CONJ_1}
	 */
	String code();

	/**
	 * Turns the content of the document into chunks.
	 *
	 * @param content content of the downloaded file
	 * @return the chunks in document order
	 */
	List<Chunk> process(byte[] content);

}
