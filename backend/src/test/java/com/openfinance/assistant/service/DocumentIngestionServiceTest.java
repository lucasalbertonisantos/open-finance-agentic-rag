package com.openfinance.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.notNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import com.openfinance.assistant.entity.Document;
import com.openfinance.assistant.entity.DocumentStatus;
import com.openfinance.assistant.model.Chunk;
import com.openfinance.assistant.model.IngestionOutcome;
import com.openfinance.assistant.repository.DocumentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link DocumentIngestionService}, with a mocked repository and a fake
 * document processor.
 */
class DocumentIngestionServiceTest {

	private static final String CODE = "SAMPLE";

	private static final byte[] CONTENT = "file content".getBytes(StandardCharsets.UTF_8);

	// SHA-256 of CONTENT
	private static final String CONTENT_HASH = "e0ac3601005dfa1864f5392aabaf7d898b1b5bab854f1acb4491bcd806b76b0c";

	private static final int MAX_NOT_FOUND_CHECKS = 3;

	private final DocumentRepository repository = mock(DocumentRepository.class);

	private final Document document = mock(Document.class);

	private DocumentIngestionService service;

	/**
	 * Registers the document and a processor that extracts {@code "text"}.
	 */
	@BeforeEach
	void setUp() {
		when(repository.findByCode(CODE)).thenReturn(Optional.of(document));
		service = new DocumentIngestionService(repository, List.of(new FakeProcessor(CODE, "text")), MAX_NOT_FOUND_CHECKS);
	}

	/**
	 * Checks that the first ingestion stores the text and the hash.
	 */
	@Test
	void storesTextAndHashOnTheFirstIngestion() {
		assertThat(service.ingest(CODE, CONTENT)).isEqualTo(IngestionOutcome.STORED);

		verify(document).setExtractedText("text");
		verify(document).setContentHash(CONTENT_HASH);
		verify(document, never()).setStatus(any());
	}

	/**
	 * Checks that the same file changes nothing.
	 */
	@Test
	void changesNothingWhenTheFileIsTheSame() {
		when(document.getContentHash()).thenReturn(CONTENT_HASH);

		assertThat(service.ingest(CODE, CONTENT)).isEqualTo(IngestionOutcome.UNCHANGED);

		verify(document, never()).setExtractedText(any());
		verify(document, never()).setContentHash(any());
	}

	/**
	 * Checks that a new file with the same text only updates the hash.
	 */
	@Test
	void onlyUpdatesTheHashWhenTheTextIsTheSame() {
		when(document.getContentHash()).thenReturn("a".repeat(64));
		when(document.getExtractedText()).thenReturn("text");

		assertThat(service.ingest(CODE, CONTENT)).isEqualTo(IngestionOutcome.FILE_REGENERATED);

		verify(document).setContentHash(CONTENT_HASH);
		verify(document, never()).setExtractedText(any());
		verify(document, never()).setStatus(any());
	}

	/**
	 * Checks that a different text moves the document to review and keeps the stored text
	 * and hash.
	 */
	@Test
	void movesToReviewWhenTheTextChanges() {
		when(document.getContentHash()).thenReturn("a".repeat(64));
		when(document.getExtractedText()).thenReturn("old text");

		assertThat(service.ingest(CODE, CONTENT)).isEqualTo(IngestionOutcome.CONTENT_CHANGED);

		verify(document).setStatus(DocumentStatus.REVIEW);
		verify(document, never()).setExtractedText(any());
		verify(document, never()).setContentHash(any());
	}

	/**
	 * Checks that an approved new version is stored even though its text changed, without
	 * changing the status, which the approval sets.
	 */
	@Test
	void storesAnApprovedNewVersion() {
		when(document.getContentHash()).thenReturn("a".repeat(64));
		when(document.getExtractedText()).thenReturn("old text");

		assertThat(service.acceptNewVersion(CODE, CONTENT)).isEqualTo(IngestionOutcome.STORED);

		verify(document).setExtractedText("text");
		verify(document).setContentHash(CONTENT_HASH);
		verify(document, never()).setStatus(any());
	}

	/**
	 * Checks that a successful check records its time and clears previous failures.
	 */
	@Test
	void recordsTheCheckAndClearsFailures() {
		service.ingest(CODE, CONTENT);

		verify(document).setLastCheckedAt(notNull());
		verify(document).setFailedChecks(0);
	}

	/**
	 * Checks that a missing source is counted without deactivating the document yet.
	 */
	@Test
	void countsAMissingSource() {
		when(document.getFailedChecks()).thenReturn(1);

		service.recordNotFound(CODE);

		verify(document).setFailedChecks(2);
		verify(document, never()).setStatus(any());
	}

	/**
	 * Checks that the third consecutive missing source deactivates the document.
	 */
	@Test
	void deactivatesAfterThreeMissingSources() {
		when(document.getFailedChecks()).thenReturn(2);

		service.recordNotFound(CODE);

		verify(document).setFailedChecks(3);
		verify(document).setStatus(DocumentStatus.DEACTIVATED);
		verify(document).setDeactivatedAt(notNull());
	}

	/**
	 * Checks that an unknown code is rejected.
	 */
	@Test
	void rejectsAnUnknownCode() {
		assertThatThrownBy(() -> service.ingest("UNKNOWN", CONTENT)).isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("UNKNOWN");
	}

	/**
	 * Checks that a registered document without implementation is rejected and not changed.
	 */
	@Test
	void rejectsADocumentWithoutImplementation() {
		when(repository.findByCode("PLANNED_ONLY")).thenReturn(Optional.of(document));

		assertThatThrownBy(() -> service.ingest("PLANNED_ONLY", CONTENT)).isInstanceOf(IllegalStateException.class)
			.hasMessageContaining("PLANNED_ONLY");
		verify(document, never()).setExtractedText(any());
	}

	/**
	 * Checks that two implementations with the same code are rejected when the service is
	 * created, which stops the application from starting.
	 */
	@Test
	void rejectsTwoImplementationsWithTheSameCode() {
		List<DocumentProcessor> processors = List.of(new FakeProcessor(CODE, "a"), new FakeProcessor(CODE, "b"));

		assertThatThrownBy(() -> new DocumentIngestionService(repository, processors, MAX_NOT_FOUND_CHECKS))
			.isInstanceOf(IllegalStateException.class)
			.hasMessageContaining(CODE);
	}

	/**
	 * Processor that always extracts the same text.
	 *
	 * @param code code of the document
	 * @param text text returned by {@link #extractText(byte[])}
	 */
	private record FakeProcessor(String code, String text) implements DocumentProcessor {

		/**
		 * Returns the fixed text.
		 *
		 * @param content ignored
		 * @return the fixed text
		 */
		@Override
		public String extractText(byte[] content) {
			return text;
		}

		/**
		 * Not used by the ingestion.
		 *
		 * @param text ignored
		 * @return an empty list
		 */
		@Override
		public List<Chunk> chunk(String text) {
			return List.of();
		}

	}

}
