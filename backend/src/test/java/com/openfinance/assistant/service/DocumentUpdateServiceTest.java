package com.openfinance.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import com.openfinance.assistant.entity.Document;
import com.openfinance.assistant.entity.DocumentChunk;
import com.openfinance.assistant.exception.DocumentDownloadException;
import com.openfinance.assistant.exception.IngestionException;
import com.openfinance.assistant.model.Chunk;
import com.openfinance.assistant.model.IngestionOutcome;
import com.openfinance.assistant.model.IngestionReport;
import com.openfinance.assistant.model.IngestionStep;
import com.openfinance.assistant.repository.DocumentChunkRepository;
import com.openfinance.assistant.repository.DocumentRepository;
import com.openfinance.assistant.utils.TokenCounterUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * Unit tests for {@link DocumentUpdateService}, with mocked steps. Each failure test checks
 * that the error names the document, the step and the reason.
 */
class DocumentUpdateServiceTest {

	private static final String CODE = "SAMPLE";

	private static final String URL = "https://example.org/sample.pdf";

	private static final byte[] CONTENT = { 1, 2, 3 };

	private static final String TEXT = "Art. 1º Texto.";

	private static final float[] EMBEDDING = { 1, 0 };

	private static final Chunk FIRST = new Chunk("Sample", "Art. 1º", "Texto um.");

	private static final Chunk SECOND = new Chunk("Sample", "Art. 2º", "Texto dois.");

	private final DocumentRepository documents = mock(DocumentRepository.class);

	private final DocumentChunkRepository chunks = mock(DocumentChunkRepository.class);

	private final DocumentDownloadService downloader = mock(DocumentDownloadService.class);

	private final DocumentIngestionService ingestion = mock(DocumentIngestionService.class);

	private final ChunkSplitterService splitter = mock(ChunkSplitterService.class);

	private final EmbeddingService embeddings = mock(EmbeddingService.class);

	private final TokenCounterUtils counter = mock(TokenCounterUtils.class);

	private final DocumentProcessor processor = mock(DocumentProcessor.class);

	private final Document document = mock(Document.class);

	private final DocumentUpdateService service = new DocumentUpdateService(documents, chunks, downloader, ingestion,
			splitter, embeddings, counter, mock(PlatformTransactionManager.class));

	/**
	 * Prepares a document whose steps all succeed: the text is new, it becomes one chunk that
	 * is split into two.
	 */
	@BeforeEach
	void setUp() {
		when(documents.findByCode(CODE)).thenReturn(Optional.of(document));
		when(document.getDownloadUrl()).thenReturn(URL);
		when(document.getExtractedText()).thenReturn(TEXT);
		when(downloader.download(URL)).thenReturn(CONTENT);
		when(ingestion.ingest(CODE, CONTENT)).thenReturn(IngestionOutcome.STORED);
		when(ingestion.processorFor(CODE)).thenReturn(processor);
		when(processor.chunk(TEXT)).thenReturn(List.of(FIRST));
		when(splitter.split(List.of(FIRST))).thenReturn(List.of(FIRST, SECOND));
		when(counter.count(anyString())).thenReturn(7);
		when(embeddings.embedPassage(anyString())).thenReturn(EMBEDDING);
	}

	/**
	 * Checks that all steps run and that the old chunks are deleted before the new ones are
	 * saved, in document order.
	 */
	@Test
	@SuppressWarnings("unchecked")
	void updatesTheDocumentThroughAllSteps() {
		IngestionReport report = service.update(CODE);

		assertThat(report).isEqualTo(new IngestionReport(CODE, IngestionOutcome.STORED, 2));
		ArgumentCaptor<List<DocumentChunk>> saved = ArgumentCaptor.forClass(List.class);
		InOrder order = inOrder(chunks);
		order.verify(chunks).deleteByDocument(document);
		order.verify(chunks).saveAll(saved.capture());
		assertThat(saved.getValue()).extracting(DocumentChunk::getPosition).containsExactly(0, 1);
		assertThat(saved.getValue()).extracting(DocumentChunk::getSection).containsExactly("Art. 1º", "Art. 2º");
		assertThat(saved.getValue()).extracting(DocumentChunk::getTokenCount).containsOnly(7);
	}

	/**
	 * Checks that the embedding is calculated from the text with the document and the label.
	 */
	@Test
	void embedsTheTextWithTheDocumentAndTheLabel() {
		service.update(CODE);

		verify(embeddings).embedPassage("Sample - Art. 1º\nTexto um.");
		verify(embeddings).embedPassage("Sample - Art. 2º\nTexto dois.");
	}

	/**
	 * Checks that an approved new version is stored and gets new chunks, even though its
	 * text changed.
	 */
	@Test
	void replacesTheChunksOfAnApprovedNewVersion() {
		when(ingestion.acceptNewVersion(CODE, CONTENT)).thenReturn(IngestionOutcome.STORED);

		IngestionReport report = service.acceptNewVersion(CODE);

		assertThat(report).isEqualTo(new IngestionReport(CODE, IngestionOutcome.STORED, 2));
		verify(ingestion, never()).ingest(CODE, CONTENT);
		verify(chunks).deleteByDocument(document);
	}

	/**
	 * Checks that the chunks are kept when the text did not change.
	 */
	@Test
	void keepsTheChunksWhenTheTextDidNotChange() {
		when(ingestion.ingest(CODE, CONTENT)).thenReturn(IngestionOutcome.UNCHANGED);

		IngestionReport report = service.update(CODE);

		assertThat(report).isEqualTo(new IngestionReport(CODE, IngestionOutcome.UNCHANGED, 0));
		verifyNoInteractions(splitter, embeddings, chunks, processor);
	}

	/**
	 * Checks that the chunks are kept when the content changed and the document moved to
	 * review.
	 */
	@Test
	void keepsTheChunksWhenTheContentChanged() {
		when(ingestion.ingest(CODE, CONTENT)).thenReturn(IngestionOutcome.CONTENT_CHANGED);

		IngestionReport report = service.update(CODE);

		assertThat(report).isEqualTo(new IngestionReport(CODE, IngestionOutcome.CONTENT_CHANGED, 0));
		verifyNoInteractions(splitter, embeddings, chunks, processor);
	}

	/**
	 * Checks the message of an unknown document.
	 */
	@Test
	void reportsAnUnknownDocument() {
		assertThatThrownBy(() -> service.update("UNKNOWN")).isInstanceOf(IngestionException.class)
			.hasMessage("Ingestion of UNKNOWN failed at step FIND_DOCUMENT (finding the document): "
					+ "Unknown document code: UNKNOWN");
	}

	/**
	 * Checks that a missing source is recorded and reported as a download failure.
	 */
	@Test
	void reportsAMissingSource() {
		when(downloader.download(URL)).thenThrow(new DocumentDownloadException("Source not found (404)", true, null));

		assertFailsAt(IngestionStep.DOWNLOAD, "Source not found (404)");
		verify(ingestion).recordNotFound(CODE);
	}

	/**
	 * Checks that a temporary download problem is reported without counting as a missing
	 * source.
	 */
	@Test
	void reportsATemporaryDownloadProblem() {
		when(downloader.download(URL)).thenThrow(new DocumentDownloadException("Source answered 503", false, null));

		assertFailsAt(IngestionStep.DOWNLOAD, "Source answered 503");
		verify(ingestion, never()).recordNotFound(anyString());
	}

	/**
	 * Checks a failure when the text is extracted and stored.
	 */
	@Test
	void reportsAFailureWhenExtractingTheText() {
		when(ingestion.ingest(CODE, CONTENT)).thenThrow(new IllegalStateException("Could not read the PDF"));

		assertFailsAt(IngestionStep.EXTRACT_TEXT, "Could not read the PDF");
	}

	/**
	 * Checks a failure when the text is split into chunks.
	 */
	@Test
	void reportsAFailureWhenChunking() {
		when(processor.chunk(TEXT)).thenThrow(new IllegalArgumentException("The manual does not have the expected layout"));

		assertFailsAt(IngestionStep.CHUNK, "The manual does not have the expected layout");
	}

	/**
	 * Checks a failure when long chunks are split.
	 */
	@Test
	void reportsAFailureWhenSplitting() {
		when(splitter.split(List.of(FIRST))).thenThrow(new IllegalStateException("Tokenizer not found"));

		assertFailsAt(IngestionStep.SPLIT, "Tokenizer not found");
	}

	/**
	 * Checks that a failure when calculating embeddings is reported and keeps the current
	 * chunks.
	 */
	@Test
	void reportsAFailureWhenEmbeddingAndKeepsTheChunks() {
		when(embeddings.embedPassage(anyString()))
			.thenThrow(new IllegalArgumentException("Text has 530 tokens; the model accepts 512"));

		assertFailsAt(IngestionStep.EMBED, "Text has 530 tokens; the model accepts 512");
		verifyNoInteractions(chunks);
	}

	/**
	 * Checks a failure when the chunks are saved.
	 */
	@Test
	void reportsAFailureWhenSaving() {
		when(chunks.saveAll(any())).thenThrow(new IllegalStateException("Database unavailable"));

		assertFailsAt(IngestionStep.SAVE, "Database unavailable");
	}

	/**
	 * Checks that the update fails at a step, with a message that names the document, the
	 * step and the reason.
	 *
	 * @param step expected step
	 * @param reason expected reason
	 */
	private void assertFailsAt(IngestionStep step, String reason) {
		assertThatThrownBy(() -> service.update(CODE)).isInstanceOfSatisfying(IngestionException.class, ex -> {
			assertThat(ex.getDocumentCode()).isEqualTo(CODE);
			assertThat(ex.getStep()).isEqualTo(step);
			assertThat(ex.getCause()).hasMessage(reason);
			assertThat(ex).hasMessage(
					"Ingestion of " + CODE + " failed at step " + step + " (" + step.getDescription() + "): " + reason);
		});
	}

}
