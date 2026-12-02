package com.openfinance.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import com.openfinance.assistant.entity.Document;
import com.openfinance.assistant.entity.DocumentStatus;
import com.openfinance.assistant.exception.IngestionException;
import com.openfinance.assistant.model.IngestionOutcome;
import com.openfinance.assistant.model.IngestionReport;
import com.openfinance.assistant.model.IngestionStep;
import com.openfinance.assistant.repository.DocumentRepository;
import com.openfinance.assistant.service.DocumentUpdateScheduler.UpdateSummary;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;

/**
 * Unit tests for {@link DocumentUpdateScheduler}.
 */
class DocumentUpdateSchedulerTest {

	private final DocumentRepository documents = mock(DocumentRepository.class);

	private final DocumentUpdateService updates = mock(DocumentUpdateService.class);

	private final DocumentUpdateScheduler scheduler = new DocumentUpdateScheduler(documents, updates);

	/**
	 * Checks that every document but the deactivated ones is updated, that a failure does
	 * not stop the others and that the summary counts each result.
	 */
	@Test
	void updatesEveryDocumentThatIsNotDeactivated() {
		List<Document> registered = List.of(document("A", DocumentStatus.PLANNED), document("B", DocumentStatus.ACTIVE),
				document("C", DocumentStatus.DEACTIVATED), document("D", DocumentStatus.REVIEW));
		when(documents.findAll(Sort.by("id"))).thenReturn(registered);
		when(updates.update("A")).thenReturn(new IngestionReport("A", IngestionOutcome.STORED, 10));
		when(updates.update("B"))
			.thenThrow(new IngestionException("B", IngestionStep.DOWNLOAD, new IllegalStateException("timeout")));
		when(updates.update("D")).thenReturn(new IngestionReport("D", IngestionOutcome.CONTENT_CHANGED, 0));

		UpdateSummary summary = scheduler.runAll();

		assertThat(summary).isEqualTo(new UpdateSummary(3,
				Map.of(IngestionOutcome.STORED, 1, IngestionOutcome.CONTENT_CHANGED, 1), 1));
		verify(updates).update("D");
		verify(updates, never()).update("C");
	}

	/**
	 * Creates a document with a code and a status.
	 *
	 * @param code code of the document
	 * @param status status of the document
	 * @return the document
	 */
	private Document document(String code, DocumentStatus status) {
		Document document = mock(Document.class);
		when(document.getCode()).thenReturn(code);
		when(document.getStatus()).thenReturn(status);
		return document;
	}

}
