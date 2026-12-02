package com.openfinance.assistant.service;

import com.openfinance.assistant.entity.Document;
import com.openfinance.assistant.exception.DocumentDownloadException;
import com.openfinance.assistant.model.IngestionOutcome;
import com.openfinance.assistant.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Downloads a registered document and ingests its content.
 *
 * <p>
 * The download happens outside a database transaction, so the database is not kept waiting
 * for the network.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentUpdateService {

	private final DocumentRepository repository;

	private final DocumentDownloadService downloader;

	private final DocumentIngestionService ingestion;

	/**
	 * Downloads a document from its download URL and ingests it.
	 *
	 * @param code code of the document in the document table
	 * @return what happened to the document
	 * @throws IllegalArgumentException if the code is not registered
	 * @throws DocumentDownloadException if the download fails; a 404 or 410 is recorded first
	 */
	public IngestionOutcome update(String code) {
		Document document = repository.findByCode(code)
			.orElseThrow(() -> new IllegalArgumentException("Unknown document code: " + code));
		byte[] content;
		try {
			content = downloader.download(document.getDownloadUrl());
		}
		catch (DocumentDownloadException ex) {
			if (ex.isNotFound()) {
				ingestion.recordNotFound(code);
			}
			log.warn("Could not download document {}: {}", code, ex.getMessage());
			throw ex;
		}
		return ingestion.ingest(code, content);
	}

}
