package com.openfinance.assistant.service.document;

import com.openfinance.assistant.service.OpenApiChunkerService;
import org.springframework.stereotype.Service;

/**
 * Processes the resources API specification, version 3.1.0 of Open Finance Brasil.
 */
@Service
public class ApiResourcesDocumentProcessor extends OpenApiDocumentProcessor {

	static final String CODE = "API_RESOURCES";

	static final String DOCUMENT_NAME = "API Resources - Open Finance Brasil";

	/**
	 * Creates the processor.
	 *
	 * @param chunker chunker of OpenAPI specifications
	 */
	public ApiResourcesDocumentProcessor(OpenApiChunkerService chunker) {
		super(chunker);
	}

	/**
	 * Returns the code of the API.
	 *
	 * @return {@code API_RESOURCES}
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
