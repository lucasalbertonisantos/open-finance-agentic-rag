package com.openfinance.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import com.openfinance.assistant.entity.Document;
import com.openfinance.assistant.entity.DocumentStatus;
import com.openfinance.assistant.exception.DocumentNotFoundException;
import com.openfinance.assistant.exception.InvalidDocumentStateException;
import com.openfinance.assistant.model.DocumentOverview;
import com.openfinance.assistant.model.IngestionOutcome;
import com.openfinance.assistant.model.IngestionReport;
import com.openfinance.assistant.repository.DocumentChunkRepository;
import com.openfinance.assistant.repository.DocumentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;

/**
 * Unit tests for {@link DocumentManagementService}, one per approval rule.
 */
class DocumentManagementServiceTest {

	private static final String CODE = "RES_CONJ_1";

	private final DocumentRepository documents = mock(DocumentRepository.class);

	private final DocumentChunkRepository chunks = mock(DocumentChunkRepository.class);

	private final DocumentUpdateService updates = mock(DocumentUpdateService.class);

	private final Document document = mock(Document.class);

	private final DocumentManagementService management = new DocumentManagementService(documents, chunks, updates);

	/**
	 * Registers the document.
	 */
	@BeforeEach
	void setUp() {
		when(documents.findByCode(CODE)).thenReturn(Optional.of(document));
	}

	/**
	 * Checks that the documents are listed with the number of their chunks.
	 */
	@Test
	void listsTheDocumentsWithTheirChunks() {
		when(documents.findAll(Sort.by("id"))).thenReturn(List.of(document));
		when(chunks.countByDocument(document)).thenReturn(97L);

		assertThat(management.list()).containsExactly(new DocumentOverview(document, 97));
	}

	/**
	 * Checks that an ingestion runs the update of the document.
	 */
	@Test
	void ingestsADocument() {
		IngestionReport report = new IngestionReport(CODE, IngestionOutcome.STORED, 97);
		when(updates.update(CODE)).thenReturn(report);

		assertThat(management.ingest(CODE)).isEqualTo(report);
	}

	/**
	 * Checks that an unknown document is rejected before any update.
	 */
	@Test
	void rejectsAnUnknownDocument() {
		assertThatThrownBy(() -> management.ingest("UNKNOWN")).isInstanceOf(DocumentNotFoundException.class);
		assertThatThrownBy(() -> management.approve("UNKNOWN")).isInstanceOf(DocumentNotFoundException.class);
		verify(updates, never()).update(anyString());
	}

	/**
	 * Checks that a planned document with chunks is activated without a new ingestion.
	 */
	@Test
	void activatesAPlannedDocumentWithChunks() {
		when(document.getStatus()).thenReturn(DocumentStatus.PLANNED);
		when(chunks.countByDocument(document)).thenReturn(97L);

		management.approve(CODE);

		verify(document).setStatus(DocumentStatus.ACTIVE);
		verify(documents).save(document);
		verify(updates, never()).acceptNewVersion(anyString());
	}

	/**
	 * Checks that a planned document without chunks is ingested before it is activated.
	 */
	@Test
	void ingestsAPlannedDocumentWithoutChunksFirst() {
		when(document.getStatus()).thenReturn(DocumentStatus.PLANNED);
		when(chunks.countByDocument(document)).thenReturn(0L);

		management.approve(CODE);

		verify(updates).acceptNewVersion(CODE);
		verify(document).setStatus(DocumentStatus.ACTIVE);
	}

	/**
	 * Checks that a document in review gets its new version before it is activated.
	 */
	@Test
	void acceptsTheNewVersionOfADocumentInReview() {
		when(document.getStatus()).thenReturn(DocumentStatus.REVIEW);

		management.approve(CODE);

		verify(updates).acceptNewVersion(CODE);
		verify(document).setStatus(DocumentStatus.ACTIVE);
	}

	/**
	 * Checks that an active document stays as it is.
	 */
	@Test
	void keepsAnActiveDocument() {
		when(document.getStatus()).thenReturn(DocumentStatus.ACTIVE);
		when(chunks.countByDocument(document)).thenReturn(97L);

		DocumentOverview overview = management.approve(CODE);

		assertThat(overview.chunkCount()).isEqualTo(97);
		verify(document, never()).setStatus(DocumentStatus.ACTIVE);
		verify(updates, never()).acceptNewVersion(anyString());
	}

	/**
	 * Checks that a deactivated document cannot be approved.
	 */
	@Test
	void rejectsADeactivatedDocument() {
		when(document.getStatus()).thenReturn(DocumentStatus.DEACTIVATED);

		assertThatThrownBy(() -> management.approve(CODE)).isInstanceOf(InvalidDocumentStateException.class)
			.hasMessage("Document RES_CONJ_1: a deactivated document cannot be approved");
		verify(document, never()).setStatus(DocumentStatus.ACTIVE);
	}

}
