package com.openfinance.assistant.service.document;

import com.openfinance.assistant.service.BcbManualChunkerService;
import com.openfinance.assistant.service.RevokedWordingRemoverService;
import com.openfinance.assistant.utils.extractor.BcbHtmlTextExtractorUtils;
import org.springframework.stereotype.Service;

/**
 * Processes the Manual de Experiência do Cliente (Customer Experience Manual), version 9.0, published by the IN BCB nº 760/2026.
 */
@Service
public class ManualCustomerExperienceDocumentProcessor extends BcbManualDocumentProcessor {

	static final String CODE = "MANUAL_CX";

	static final String DOCUMENT_NAME = "Manual de Experiência do Cliente no Open Finance (IN BCB nº 760/2026)";

	/**
	 * Creates the processor.
	 *
	 * @param extractor extractor of the HTML of the regulation search
	 * @param revokedWordingRemover remover of revoked wording
	 * @param chunker chunker of manuals
	 */
	public ManualCustomerExperienceDocumentProcessor(BcbHtmlTextExtractorUtils extractor,
			RevokedWordingRemoverService revokedWordingRemover, BcbManualChunkerService chunker) {
		super(extractor, revokedWordingRemover, chunker);
	}

	/**
	 * Returns the code of the manual.
	 *
	 * @return {@code MANUAL_CX}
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
