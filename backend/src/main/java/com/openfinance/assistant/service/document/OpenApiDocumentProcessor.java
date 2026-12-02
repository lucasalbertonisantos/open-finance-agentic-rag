package com.openfinance.assistant.service.document;

import java.nio.charset.StandardCharsets;
import java.util.List;

import com.openfinance.assistant.model.Chunk;
import com.openfinance.assistant.service.DocumentProcessor;
import com.openfinance.assistant.service.OpenApiChunkerService;

/**
 * Base of the Open Finance Brasil API specifications, published as OpenAPI YAML files. The
 * specifications share the same format, so each implementation only informs its code and
 * name.
 */
public abstract class OpenApiDocumentProcessor implements DocumentProcessor {

	private final OpenApiChunkerService chunker;

	/**
	 * Creates the processor.
	 *
	 * @param chunker chunker of OpenAPI specifications
	 */
	protected OpenApiDocumentProcessor(OpenApiChunkerService chunker) {
		this.chunker = chunker;
	}

	/**
	 * Returns the name of the API used in citations.
	 *
	 * @return the name registered in the document table
	 */
	protected abstract String documentName();

	/**
	 * Returns the specification as it was published. It is stored to detect changes, and
	 * becomes readable text only when split into chunks.
	 *
	 * @param content content of the YAML file
	 * @return the YAML text
	 */
	@Override
	public String extractText(byte[] content) {
		return new String(content, StandardCharsets.UTF_8);
	}

	/**
	 * Splits the specification into overview, operation, schema and security chunks.
	 *
	 * @param text text returned by {@link #extractText(byte[])}
	 * @return the chunks
	 */
	@Override
	public List<Chunk> chunk(String text) {
		return chunker.chunk(documentName(), text);
	}

}
