package com.openfinance.assistant.service.document;

import com.openfinance.assistant.service.BcbHtmlTextExtractorService;
import com.openfinance.assistant.service.BcbManualChunkerService;
import org.springframework.stereotype.Service;

/**
 * Processes the Manual de Escopo de Dados e Serviços (Data and Services Scope Manual), version 8.0, published by the IN BCB nº 759/2026.
 */
@Service
public class ManualScopeDocumentProcessor extends BcbManualDocumentProcessor {

	static final String CODE = "MANUAL_SCOPE";

	static final String DOCUMENT_NAME = "Manual de Escopo de Dados e Serviços do Open Finance (IN BCB nº 759/2026)";

	/**
	 * Creates the processor.
	 *
	 * @param extractor extractor of the HTML of the regulation search
	 * @param chunker chunker of manuals
	 */
	public ManualScopeDocumentProcessor(BcbHtmlTextExtractorService extractor, BcbManualChunkerService chunker) {
		super(extractor, chunker);
	}

	/**
	 * Returns the code of the manual.
	 *
	 * @return {@code MANUAL_SCOPE}
	 */
	@Override
	public String code() {
		return CODE;
	}

	/**
	 * Returns the name of the manual used in citations.
	 *
	 * @return the name registered in the document table
	 */
	@Override
	protected String documentName() {
		return DOCUMENT_NAME;
	}

}
