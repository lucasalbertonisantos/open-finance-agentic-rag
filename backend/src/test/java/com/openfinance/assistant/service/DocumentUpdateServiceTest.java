package com.openfinance.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import com.openfinance.assistant.entity.Document;
import com.openfinance.assistant.exception.DocumentDownloadException;
import com.openfinance.assistant.model.IngestionOutcome;
import com.openfinance.assistant.repository.DocumentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link DocumentUpdateService}, with mocked collaborators.
 */
class DocumentUpdateServiceTest {

	private static final String CODE = "SAMPLE";

	private static final String URL = "https://example.org/sample.pdf";

	private static final byte[] CONTENT = { 1, 2, 3 };

	private final DocumentRepository repository = mock(DocumentRepository.class);

	private final DocumentDownloadService downloader = mock(DocumentDownloadService.class);

	private final DocumentIngestionService ingestion = mock(DocumentIngestionService.class);

	private final DocumentUpdateService service = new DocumentUpdateService(repository, downloader, ingestion);

	/**
	 * Registers a document with its download URL.
	 */
	@BeforeEach
	void setUp() {
		Document document = mock(Document.class);
		when(document.getDownloadUrl()).thenReturn(URL);
		when(repository.findByCode(CODE)).thenReturn(Optional.of(document));
	}

	/**
	 * Checks that the downloaded content is ingested.
	 */
	@Test
	void ingestsTheDownloadedContent() {
		when(downloader.download(URL)).thenReturn(CONTENT);
		when(ingestion.ingest(CODE, CONTENT)).thenReturn(IngestionOutcome.STORED);

		assertThat(service.update(CODE)).isEqualTo(IngestionOutcome.STORED);
	}

	/**
	 * Checks that a missing source is recorded and reported.
	 */
	@Test
	void recordsAMissingSource() {
		when(downloader.download(URL)).thenThrow(new DocumentDownloadException("404", true, null));

		assertThatThrownBy(() -> service.update(CODE)).isInstanceOf(DocumentDownloadException.class);

		verify(ingestion).recordNotFound(CODE);
		verify(ingestion, never()).ingest(anyString(), any());
	}

	/**
	 * Checks that a temporary problem is reported without counting as a missing source.
	 */
	@Test
	void doesNotRecordATemporaryProblem() {
		when(downloader.download(URL)).thenThrow(new DocumentDownloadException("timeout", false, null));

		assertThatThrownBy(() -> service.update(CODE)).isInstanceOf(DocumentDownloadException.class);

		verify(ingestion, never()).recordNotFound(anyString());
		verify(ingestion, never()).ingest(anyString(), any());
	}

	/**
	 * Checks that an unknown code is rejected before any download.
	 */
	@Test
	void rejectsAnUnknownCode() {
		assertThatThrownBy(() -> service.update("UNKNOWN")).isInstanceOf(IllegalArgumentException.class);

		verify(downloader, never()).download(anyString());
	}

}
