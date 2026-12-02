package com.openfinance.assistant.service.document;

import com.openfinance.assistant.service.BcbHtmlTextExtractorService;
import com.openfinance.assistant.service.BcbManualChunkerService;
import org.springframework.stereotype.Service;

/**
 * Processes the Manual de APIs (APIs Manual), version 7.0, published by the IN BCB nº 615/2025.
 */
@Service
public class ManualApisDocumentProcessor extends BcbManualDocumentProcessor {

	static final String CODE = "MANUAL_APIS";

	static final String DOCUMENT_NAME = "Manual de APIs do Open Finance (IN BCB nº 615/2025)";

	/**
	 * Creates the processor.
	 *
	 * @param extractor extractor of the HTML of the regulation search
	 * @param chunker chunker of manuals
	 */
	public ManualApisDocumentProcessor(BcbHtmlTextExtractorService extractor, BcbManualChunkerService chunker) {
		super(extractor, chunker);
	}

	/**
	 * Returns the code of the manual.
	 *
	 * @return {@code MANUAL_APIS}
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
