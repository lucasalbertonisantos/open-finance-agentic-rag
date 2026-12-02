package com.openfinance.assistant.service.document;

import java.util.List;
import java.util.Set;

import com.openfinance.assistant.model.Chunk;
import com.openfinance.assistant.service.ArticleChunkerService;
import com.openfinance.assistant.service.DocumentProcessor;
import com.openfinance.assistant.utils.extractor.PageHeaderFooterRemoverUtils;
import com.openfinance.assistant.utils.extractor.PdfTextExtractorUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Processes the Resolução Conjunta nº 1/2020 (Joint Resolution No. 1), the base regulation of
 * Open Finance, published as a PDF by Banco Central do Brasil.
 *
 * <p>
 * The text is extracted from the PDF, the header and footer printed on each page are
 * removed, and the regulation is split into one chunk per article.
 */
@Service
@RequiredArgsConstructor
public class JointRes1DocumentProcessor implements DocumentProcessor {

	static final String CODE = "RES_CONJ_1";

	static final String DOCUMENT_NAME = "Resolução Conjunta nº 1/2020";

	/** Classification label printed at the top of every page. */
	static final String PAGE_HEADER = "Interno";

	/** Start of the footer printed from page 2 on, followed by the page number. */
	static final String PAGE_FOOTER_START = "Resolução Conjunta nº 1, de 4 de maio de 2020 Página ";

	private final PdfTextExtractorUtils extractor;

	private final PageHeaderFooterRemoverUtils remover;

	private final ArticleChunkerService chunker;

	/**
	 * Returns the code of the Resolução Conjunta nº 1/2020.
	 *
	 * @return {@code RES_CONJ_1}
	 */
	@Override
	public String code() {
		return CODE;
	}

	/**
	 * Extracts the text of the PDF and removes the page header and footer.
	 *
	 * @param content content of the PDF file
	 * @return the text of the regulation
	 */
	@Override
	public String extractText(byte[] content) {
		return remover.remove(extractor.extract(content), Set.of(PAGE_HEADER), PAGE_FOOTER_START);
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
