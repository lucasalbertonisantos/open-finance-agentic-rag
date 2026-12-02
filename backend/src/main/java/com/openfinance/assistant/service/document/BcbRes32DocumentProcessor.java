package com.openfinance.assistant.service.document;

import java.util.List;

import com.openfinance.assistant.model.Chunk;
import com.openfinance.assistant.service.ArticleChunkerService;
import com.openfinance.assistant.service.DocumentProcessor;
import com.openfinance.assistant.service.RevokedWordingRemoverService;
import com.openfinance.assistant.utils.extractor.BcbHtmlTextExtractorUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Processes the Resolução BCB nº 32/2020 (BCB Resolution No. 32), which sets the technical
 * requirements and operational procedures of Open Finance, published as HTML by Banco
 * Central do Brasil.
 *
 * <p>
 * The revoked wording, struck through in the HTML, is removed, and the regulation is split
 * into one chunk per article.
 */
@Service
@RequiredArgsConstructor
public class BcbRes32DocumentProcessor implements DocumentProcessor {

	static final String CODE = "RES_BCB_32";

	static final String DOCUMENT_NAME = "Resolução BCB nº 32/2020";

	private final BcbHtmlTextExtractorUtils extractor;

	private final RevokedWordingRemoverService revokedWordingRemover;

	private final ArticleChunkerService chunker;

	/**
	 * Returns the code of the Resolução BCB nº 32/2020.
	 *
	 * @return {@code RES_BCB_32}
	 */
	@Override
	public String code() {
		return CODE;
	}

	/**
	 * Extracts the current text of the regulation, without the revoked wording.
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
	 * Splits the regulation into the preamble and one chunk per article.
	 *
	 * @param text text returned by {@link #extractText(byte[])}
	 * @return the chunks in document order
	 */
	@Override
	public List<Chunk> chunk(String text) {
		return chunker.chunk(DOCUMENT_NAME, text);
	}

}
