package com.openfinance.assistant.service.document;

import com.openfinance.assistant.service.OpenApiChunkerService;
import org.springframework.stereotype.Service;

/**
 * Processes the consent API specification, version 3.4.0 of Open Finance Brasil.
 */
@Service
public class ApiConsentsDocumentProcessor extends OpenApiDocumentProcessor {

	static final String CODE = "API_CONSENTS";

	static final String DOCUMENT_NAME = "API Consents - Open Finance Brasil";

	/**
	 * Creates the processor.
	 *
	 * @param chunker chunker of OpenAPI specifications
	 */
	public ApiConsentsDocumentProcessor(OpenApiChunkerService chunker) {
		super(chunker);
	}

	/**
	 * Returns the code of the API.
	 *
	 * @return {@code API_CONSENTS}
	 */
	@Override
	public String code() {
		return CODE;
	}

	/**
	 * Returns the name of the API used in citations.
	 *
	 * @return the name registered in the document table
	 */
	@Override
	protected String documentName() {
		return DOCUMENT_NAME;
	}

}
