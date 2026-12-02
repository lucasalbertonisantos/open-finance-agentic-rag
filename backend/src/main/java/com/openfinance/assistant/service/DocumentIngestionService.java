package com.openfinance.assistant.service;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.openfinance.assistant.entity.Document;
import com.openfinance.assistant.entity.DocumentStatus;
import com.openfinance.assistant.model.IngestionOutcome;
import com.openfinance.assistant.repository.DocumentRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Stores the text of a document and detects changes in its content. It is the context of
 * the Strategy pattern: it selects the {@link DocumentProcessor} by the code of the document.
 *
 * <p>
 * A different file with the same text only updates the hash. A different text moves the
 * document to review and keeps the stored text until the change is reviewed. A source that
 * answers 404 or 410 in a configured number of consecutive checks
 * ({@code openfinance.document.max-not-found-checks}) deactivates the document.
 */
@Slf4j
@Service
public class DocumentIngestionService {

	private final DocumentRepository repository;

	/** Consecutive 404 or 410 responses that deactivate a document. */
	private final int maxNotFoundChecks;

	private final Map<String, DocumentProcessor> processors;

	/**
	 * Creates the service with every {@link DocumentProcessor} found by Spring.
	 *
	 * @param repository access to the document table
	 * @param processors all implementations, one per document code
	 * @param maxNotFoundChecks consecutive 404 or 410 responses that deactivate a document
	 * @throws IllegalStateException if two implementations have the same code, which stops
	 * the application from starting
	 */
	public DocumentIngestionService(DocumentRepository repository, List<DocumentProcessor> processors,
			@Value("${openfinance.document.max-not-found-checks}") int maxNotFoundChecks) {
		this.repository = repository;
		this.maxNotFoundChecks = maxNotFoundChecks;
		this.processors = processors.stream()
			.collect(Collectors.toMap(DocumentProcessor::code, Function.identity(), (first, second) -> {
				throw new IllegalStateException("Two document processors have the code " + first.code());
			}));
	}

	/**
	 * Ingests the downloaded content of a document.
	 *
	 * @param code code of the document in the document table
	 * @param content content of the downloaded file
	 * @return what happened to the document
	 * @throws IllegalArgumentException if the code is not registered
	 * @throws IllegalStateException if the document has no implementation yet
	 */
	@Transactional
	public IngestionOutcome ingest(String code, byte[] content) {
		Document document = repository.findByCode(code)
			.orElseThrow(() -> new IllegalArgumentException("Unknown document code: " + code));
		DocumentProcessor processor = processorFor(code);
		document.setLastCheckedAt(Instant.now());
		document.setFailedChecks(0);

		String hash = sha256(content);
		if (hash.equals(document.getContentHash())) {
			return IngestionOutcome.UNCHANGED;
		}

		String text = processor.extractText(content);
		if (document.getExtractedText() == null) {
			document.setExtractedText(text);
			document.setContentHash(hash);
			return IngestionOutcome.STORED;
		}
		if (text.equals(document.getExtractedText())) {
			document.setContentHash(hash);
			return IngestionOutcome.FILE_REGENERATED;
		}

		document.setStatus(DocumentStatus.REVIEW);
		log.warn("The content of document {} changed; it was moved to review", code);
		return IngestionOutcome.CONTENT_CHANGED;
	}

	/**
	 * Stores the text of a new version of a document, even if it differs from the stored
	 * one, because the change was approved.
	 *
	 * @param code code of the document in the document table
	 * @param content content of the downloaded file
	 * @return {@link IngestionOutcome#STORED}
	 * @throws IllegalArgumentException if the code is not registered
	 * @throws IllegalStateException if the document has no implementation yet
	 */
	@Transactional
	public IngestionOutcome acceptNewVersion(String code, byte[] content) {
		Document document = repository.findByCode(code)
			.orElseThrow(() -> new IllegalArgumentException("Unknown document code: " + code));
		DocumentProcessor processor = processorFor(code);
		document.setLastCheckedAt(Instant.now());
		document.setFailedChecks(0);
		document.setExtractedText(processor.extractText(content));
		document.setContentHash(sha256(content));
		log.info("The new version of document {} was accepted", code);
		return IngestionOutcome.STORED;
	}

	/**
	 * Records that the source of a document answered 404 or 410. The document is deactivated
	 * after the configured number of consecutive answers like this.
	 *
	 * @param code code of the document in the document table
	 * @throws IllegalArgumentException if the code is not registered
	 */
	@Transactional
	public void recordNotFound(String code) {
		Document document = repository.findByCode(code)
			.orElseThrow(() -> new IllegalArgumentException("Unknown document code: " + code));
		int failedChecks = document.getFailedChecks() + 1;
		document.setFailedChecks(failedChecks);
		document.setLastCheckedAt(Instant.now());
		if (failedChecks >= maxNotFoundChecks) {
			document.setStatus(DocumentStatus.DEACTIVATED);
			document.setDeactivatedAt(Instant.now());
			log.warn("The source of document {} was not found {} times; it was deactivated", code, failedChecks);
		}
	}

	/**
	 * Finds the implementation of a document.
	 *
	 * @param code code of the document
	 * @return the implementation
	 * @throws IllegalStateException if there is no implementation for the code
	 */
	public DocumentProcessor processorFor(String code) {
		DocumentProcessor processor = processors.get(code);
		if (processor == null) {
			throw new IllegalStateException("No document processor for code " + code);
		}
		return processor;
	}

	/**
	 * Calculates the SHA-256 hash of a content.
	 *
	 * @param content content to hash
	 * @return the hash in 64 hexadecimal characters
	 */
	private String sha256(byte[] content) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
		}
		catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("SHA-256 is not available", ex);
		}
	}

}
