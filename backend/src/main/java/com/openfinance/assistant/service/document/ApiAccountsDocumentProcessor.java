package com.openfinance.assistant.service.document;

import com.openfinance.assistant.service.OpenApiChunkerService;
import org.springframework.stereotype.Service;

/**
 * Processes the accounts API specification, version 2.5.1 of Open Finance Brasil.
 */
@Service
public class ApiAccountsDocumentProcessor extends OpenApiDocumentProcessor {

	static final String CODE = "API_ACCOUNTS";

	static final String DOCUMENT_NAME = "API Accounts - Open Finance Brasil";

	/**
	 * Creates the processor.
	 *
	 * @param chunker chunker of OpenAPI specifications
	 */
	public ApiAccountsDocumentProcessor(OpenApiChunkerService chunker) {
		super(chunker);
	}

	/**
	 * Returns the code of the API.
	 *
	 * @return {@code API_ACCOUNTS}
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
