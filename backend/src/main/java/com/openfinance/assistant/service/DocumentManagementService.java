package com.openfinance.assistant.service;

import java.util.List;

import com.openfinance.assistant.entity.Document;
import com.openfinance.assistant.entity.DocumentStatus;
import com.openfinance.assistant.exception.DocumentNotFoundException;
import com.openfinance.assistant.exception.IngestionException;
import com.openfinance.assistant.exception.InvalidDocumentStateException;
import com.openfinance.assistant.model.DocumentOverview;
import com.openfinance.assistant.model.IngestionReport;
import com.openfinance.assistant.repository.DocumentChunkRepository;
import com.openfinance.assistant.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

/**
 * Lists, ingests and approves documents on request.
 *
 * <p>
 * Approving makes a document available to answers ({@link DocumentStatus#ACTIVE}):
 * <ul>
 * <li>a planned document with chunks is activated;</li>
 * <li>a planned document without chunks is ingested first;</li>
 * <li>a document in review gets its new version: text, chunks and embeddings are
 * replaced;</li>
 * <li>an active document stays as it is;</li>
 * <li>a deactivated document cannot be approved, because its source no longer exists.</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentManagementService {

	private final DocumentRepository documents;

	private final DocumentChunkRepository chunks;

	private final DocumentUpdateService updates;

	/**
	 * Lists the registered documents with the number of their chunks.
	 *
	 * @return the documents, in registration order
	 */
	public List<DocumentOverview> list() {
		return documents.findAll(Sort.by("id"))
			.stream()
			.map(document -> new DocumentOverview(document, chunks.countByDocument(document)))
			.toList();
	}

	/**
	 * Runs the update of a document now.
	 *
	 * @param code code of the document
	 * @return what happened and how many chunks were saved
	 * @throws DocumentNotFoundException if the code is not registered
	 * @throws IngestionException if a step fails
	 */
	public IngestionReport ingest(String code) {
		find(code);
		return updates.update(code);
	}

	/**
	 * Approves a document, so that it is used in answers.
	 *
	 * @param code code of the document
	 * @return the document and its chunks after the approval
	 * @throws DocumentNotFoundException if the code is not registered
	 * @throws InvalidDocumentStateException if the document is deactivated
	 * @throws IngestionException if the ingestion needed before the approval fails
	 */
	public DocumentOverview approve(String code) {
		Document document = find(code);
		DocumentStatus status = document.getStatus();
		if (status == DocumentStatus.DEACTIVATED) {
			throw new InvalidDocumentStateException(code, "a deactivated document cannot be approved");
		}
		if (status == DocumentStatus.REVIEW
				|| (status == DocumentStatus.PLANNED && chunks.countByDocument(document) == 0)) {
			updates.acceptNewVersion(code);
		}
		if (status != DocumentStatus.ACTIVE) {
			activate(code);
			log.info("Document {} approved", code);
		}
		Document approved = find(code);
		return new DocumentOverview(approved, chunks.countByDocument(approved));
	}

	/**
	 * Marks a document as active.
	 *
	 * @param code code of the document
	 */
	private void activate(String code) {
		Document document = find(code);
		document.setStatus(DocumentStatus.ACTIVE);
		documents.save(document);
	}

	/**
	 * Finds a document by its code.
	 *
	 * @param code code of the document
	 * @return the document
	 * @throws DocumentNotFoundException if the code is not registered
	 */
	private Document find(String code) {
		return documents.findByCode(code).orElseThrow(() -> new DocumentNotFoundException(code));
	}

}
