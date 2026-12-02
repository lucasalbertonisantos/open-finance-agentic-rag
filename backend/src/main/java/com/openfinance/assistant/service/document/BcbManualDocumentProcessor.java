package com.openfinance.assistant.service.document;

import java.util.List;

import com.openfinance.assistant.model.Chunk;
import com.openfinance.assistant.service.BcbManualChunkerService;
import com.openfinance.assistant.service.DocumentProcessor;
import com.openfinance.assistant.service.RevokedWordingRemoverService;
import com.openfinance.assistant.utils.extractor.BcbHtmlTextExtractorUtils;

/**
 * Base of the Open Finance manuals, which Banco Central do Brasil publishes as HTML inside
 * normative instructions. The manuals share the same layout, so each implementation only
 * informs its code and name.
 */
public abstract class BcbManualDocumentProcessor implements DocumentProcessor {

	private final BcbHtmlTextExtractorUtils extractor;

	private final RevokedWordingRemoverService revokedWordingRemover;

	private final BcbManualChunkerService chunker;

	/**
	 * Creates the processor.
	 *
	 * @param extractor extractor of the HTML of the regulation search
	 * @param revokedWordingRemover remover of revoked wording
	 * @param chunker chunker of manuals
	 */
	protected BcbManualDocumentProcessor(BcbHtmlTextExtractorUtils extractor,
			RevokedWordingRemoverService revokedWordingRemover, BcbManualChunkerService chunker) {
		this.extractor = extractor;
		this.revokedWordingRemover = revokedWordingRemover;
		this.chunker = chunker;
	}

	/**
	 * Returns the name of the manual used in citations.
	 *
	 * @return the name registered in the document table
	 */
	protected abstract String documentName();

	/**
	 * Extracts the current text of the normative instruction that publishes the manual,
	 * without revoked wording.
	 *
	 * @param content JSON returned by the regulation search
	 * @return the text, one paragraph per line
	 */
	@Override
	public String extractText(byte[] content) {
		String html = extractor.htmlOf(content);
		return extractor.toText(revokedWordingRemover.remove(html));
	}

	/**
	 * Splits the manual into the normative instruction, the annex, its sections and items,
	 * and the technical note.
	 *
	 * @param text text returned by {@link #extractText(byte[])}
	 * @return the chunks in document order
	 */
	@Override
	public List<Chunk> chunk(String text) {
		return chunker.chunk(documentName(), text);
	}

}
