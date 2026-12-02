package com.openfinance.assistant.controller;

import java.util.List;

import com.openfinance.assistant.dto.DocumentResponse;
import com.openfinance.assistant.dto.IngestionResponse;
import com.openfinance.assistant.service.DocumentManagementService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * API to list, ingest and approve the covered documents. It has no authentication yet, so it
 * must not be exposed outside the local machine.
 */
@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

	private final DocumentManagementService management;

	/**
	 * Lists the registered documents.
	 *
	 * @return the documents with their status and number of chunks
	 */
	@GetMapping
	public List<DocumentResponse> list() {
		return management.list().stream().map(DocumentResponse::from).toList();
	}

	/**
	 * Runs the update of a document now.
	 *
	 * @param code code of the document
	 * @return what happened and how many chunks were saved
	 */
	@PostMapping("/{code}/ingest")
	public IngestionResponse ingest(@PathVariable String code) {
		return IngestionResponse.from(management.ingest(code));
	}

	/**
	 * Approves a document, so that it is used in answers.
	 *
	 * @param code code of the document
	 * @return the document after the approval
	 */
	@PostMapping("/{code}/approve")
	public DocumentResponse approve(@PathVariable String code) {
		return DocumentResponse.from(management.approve(code));
	}

}
