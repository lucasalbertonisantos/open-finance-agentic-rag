package com.openfinance.assistant.service.document;

import com.openfinance.assistant.service.BcbHtmlTextExtractorService;
import com.openfinance.assistant.service.BcbManualChunkerService;
import org.springframework.stereotype.Service;

/**
 * Processes the Manual de Segurança (Security Manual), version 5.0, published by the IN BCB nº 720/2026.
 */
@Service
public class ManualSecurityDocumentProcessor extends BcbManualDocumentProcessor {

	static final String CODE = "MANUAL_SECURITY";

	static final String DOCUMENT_NAME = "Manual de Segurança do Open Finance (IN BCB nº 720/2026)";

	/**
	 * Creates the processor.
	 *
	 * @param extractor extractor of the HTML of the regulation search
	 * @param chunker chunker of manuals
	 */
	public ManualSecurityDocumentProcessor(BcbHtmlTextExtractorService extractor, BcbManualChunkerService chunker) {
		super(extractor, chunker);
	}

	/**
	 * Returns the code of the manual.
	 *
	 * @return {@code MANUAL_SECURITY}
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
