package com.openfinance.assistant.service;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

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
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Updates a registered document: downloads it, stores its text and replaces its chunks with
 * their embeddings.
 *
 * <p>
 * The steps are chained with a step builder: each method runs one step and returns the object
 * of the next one, so the compiler enforces their order:
 *
 * <pre>{@code
 * start(code).download().extractText().chunk().split().embed().save();
 * }</pre>
 *
 * To accept a new version that was approved, the text step is replaced:
 *
 * <pre>{@code
 * start(code).download().acceptNewVersion().chunk().split().embed().save();
 * }</pre>
 *
 * A failure in any step becomes an {@link IngestionException} that names the document, the
 * step and the reason. When the text did not change, or changed and needs review, the next
 * steps do nothing and the current chunks are kept. Only the last step writes the chunks, in
 * one transaction, so a failure never leaves them half replaced.
 */
@Slf4j
@Service
public class DocumentUpdateService {

	private final DocumentRepository documents;

	private final DocumentChunkRepository chunks;

	private final DocumentDownloadService downloader;

	private final DocumentIngestionService ingestion;

	private final ChunkSplitterService splitter;

	private final EmbeddingService embeddings;

	private final TokenCounterUtils counter;

	private final TransactionTemplate transaction;

	/**
	 * Creates the service.
	 *
	 * @param documents access to the document table
	 * @param chunks access to the chunks
	 * @param downloader downloader of the official files
	 * @param ingestion storage of the text and selection of the document implementation
	 * @param splitter splitter of long chunks
	 * @param embeddings calculator of embeddings
	 * @param counter counter of tokens of the embedding model
	 * @param transactionManager manager of the transaction that saves the chunks
	 */
	public DocumentUpdateService(DocumentRepository documents, DocumentChunkRepository chunks,
			DocumentDownloadService downloader, DocumentIngestionService ingestion, ChunkSplitterService splitter,
			EmbeddingService embeddings, TokenCounterUtils counter, PlatformTransactionManager transactionManager) {
		this.documents = documents;
		this.chunks = chunks;
		this.downloader = downloader;
		this.ingestion = ingestion;
		this.splitter = splitter;
		this.embeddings = embeddings;
		this.counter = counter;
		this.transaction = new TransactionTemplate(transactionManager);
	}

	/**
	 * Runs all steps of the update of a document.
	 *
	 * @param code code of the document in the document table
	 * @return what happened and how many chunks were saved
	 * @throws IngestionException if a step fails
	 */
	public IngestionReport update(String code) {
		return start(code).download().extractText().chunk().split().embed().save();
	}

	/**
	 * Runs all steps for an approved new version: its text is stored even if it differs from
	 * the current one, and its chunks are replaced.
	 *
	 * @param code code of the document in the document table
	 * @return what happened and how many chunks were saved
	 * @throws IngestionException if a step fails
	 */
	public IngestionReport acceptNewVersion(String code) {
		return start(code).download().acceptNewVersion().chunk().split().embed().save();
	}

	/**
	 * Starts the update: finds the document.
	 *
	 * @param code code of the document in the document table
	 * @return the download step
	 * @throws IngestionException if the code is not registered
	 */
	public Download start(String code) {
		Document document = step(code, IngestionStep.FIND_DOCUMENT,
				() -> documents.findByCode(code)
					.orElseThrow(() -> new IllegalArgumentException("Unknown document code: " + code)));
		return new Download(code, document.getDownloadUrl());
	}

	/**
	 * Runs a step, logs its duration and turns any failure into an {@link IngestionException}.
	 *
	 * @param <T> type of the result of the step
	 * @param code code of the document
	 * @param step step being run
	 * @param action work of the step
	 * @return the result of the step
	 * @throws IngestionException if the step fails
	 */
	private <T> T step(String code, IngestionStep step, Supplier<T> action) {
		long start = System.nanoTime();
		try {
			T result = action.get();
			log.info("{}: {} done in {} ms", code, step, (System.nanoTime() - start) / 1_000_000);
			return result;
		}
		catch (RuntimeException ex) {
			throw new IngestionException(code, step, ex);
		}
	}

	/**
	 * Logs that a step was skipped because the chunks are kept.
	 *
	 * @param code code of the document
	 * @param step skipped step
	 * @param outcome result of the text step
	 */
	private void logSkipped(String code, IngestionStep step, IngestionOutcome outcome) {
		log.info("{}: {} skipped, chunks kept ({})", code, step, outcome);
	}

	/**
	 * Step that downloads the file.
	 */
	public final class Download {

		private final String code;

		private final String url;

		private Download(String code, String url) {
			this.code = code;
			this.url = url;
		}

		/**
		 * Downloads the file. A source that answers 404 or 410 is recorded, so it can be
		 * deactivated after repeated failures.
		 *
		 * @return the text step
		 * @throws IngestionException if the download fails
		 */
		public ExtractText download() {
			byte[] content = step(code, IngestionStep.DOWNLOAD, () -> {
				try {
					return downloader.download(url);
				}
				catch (DocumentDownloadException ex) {
					if (ex.isNotFound()) {
						ingestion.recordNotFound(code);
					}
					throw ex;
				}
			});
			return new ExtractText(code, content);
		}

	}

	/**
	 * Step that extracts, compares and stores the text.
	 */
	public final class ExtractText {

		private final String code;

		private final byte[] content;

		private ExtractText(String code, byte[] content) {
			this.code = code;
			this.content = content;
		}

		/**
		 * Extracts the text, compares it with the stored one and stores it when it is new.
		 *
		 * @return the chunk step
		 * @throws IngestionException if the text cannot be extracted or stored
		 */
		public ChunkText extractText() {
			IngestionOutcome outcome = step(code, IngestionStep.EXTRACT_TEXT,
					() -> ingestion.ingest(code, content));
			String text = outcome == IngestionOutcome.STORED
					? documents.findByCode(code).map(Document::getExtractedText).orElseThrow() : null;
			return new ChunkText(code, outcome, text);
		}

		/**
		 * Extracts and stores the text of an approved new version, even if it differs from
		 * the stored one.
		 *
		 * @return the chunk step
		 * @throws IngestionException if the text cannot be extracted or stored
		 */
		public ChunkText acceptNewVersion() {
			IngestionOutcome outcome = step(code, IngestionStep.EXTRACT_TEXT,
					() -> ingestion.acceptNewVersion(code, content));
			String text = documents.findByCode(code).map(Document::getExtractedText).orElseThrow();
			return new ChunkText(code, outcome, text);
		}

	}

	/**
	 * Step that splits the text into chunks.
	 */
	public final class ChunkText {

		private final String code;

		private final IngestionOutcome outcome;

		private final String text;

		private ChunkText(String code, IngestionOutcome outcome, String text) {
			this.code = code;
			this.outcome = outcome;
			this.text = text;
		}

		/**
		 * Splits the text with the implementation of the document.
		 *
		 * @return the split step
		 * @throws IngestionException if the text cannot be split
		 */
		public SplitChunks chunk() {
			if (outcome != IngestionOutcome.STORED) {
				logSkipped(code, IngestionStep.CHUNK, outcome);
				return new SplitChunks(code, outcome, List.of());
			}
			List<Chunk> result = step(code, IngestionStep.CHUNK, () -> ingestion.processorFor(code).chunk(text));
			log.info("{}: {} chunks", code, result.size());
			return new SplitChunks(code, outcome, result);
		}

	}

	/**
	 * Step that splits the long chunks.
	 */
	public final class SplitChunks {

		private final String code;

		private final IngestionOutcome outcome;

		private final List<Chunk> chunkList;

		private SplitChunks(String code, IngestionOutcome outcome, List<Chunk> chunkList) {
			this.code = code;
			this.outcome = outcome;
			this.chunkList = chunkList;
		}

		/**
		 * Splits the chunks that are longer than the token limit.
		 *
		 * @return the embedding step
		 * @throws IngestionException if the chunks cannot be split
		 */
		public Embed split() {
			if (outcome != IngestionOutcome.STORED) {
				logSkipped(code, IngestionStep.SPLIT, outcome);
				return new Embed(code, outcome, List.of());
			}
			List<Chunk> result = step(code, IngestionStep.SPLIT, () -> splitter.split(chunkList));
			log.info("{}: {} chunks after the split", code, result.size());
			return new Embed(code, outcome, result);
		}

	}

	/**
	 * Step that calculates the embeddings.
	 */
	public final class Embed {

		private final String code;

		private final IngestionOutcome outcome;

		private final List<Chunk> chunkList;

		private Embed(String code, IngestionOutcome outcome, List<Chunk> chunkList) {
			this.code = code;
			this.outcome = outcome;
			this.chunkList = chunkList;
		}

		/**
		 * Calculates the embedding of each chunk, from its text with the document and the
		 * label.
		 *
		 * @return the save step
		 * @throws IngestionException if an embedding cannot be calculated
		 */
		public Save embed() {
			if (outcome != IngestionOutcome.STORED) {
				logSkipped(code, IngestionStep.EMBED, outcome);
				return new Save(code, outcome, List.of());
			}
			List<EmbeddedChunk> result = step(code, IngestionStep.EMBED, () -> {
				List<EmbeddedChunk> embedded = new ArrayList<>();
				for (Chunk chunk : chunkList) {
					String text = chunk.embeddingText();
					embedded.add(new EmbeddedChunk(chunk, counter.count(text), embeddings.embedPassage(text)));
				}
				return embedded;
			});
			return new Save(code, outcome, result);
		}

	}

	/**
	 * Step that replaces the chunks of the document.
	 */
	public final class Save {

		private final String code;

		private final IngestionOutcome outcome;

		private final List<EmbeddedChunk> embedded;

		private Save(String code, IngestionOutcome outcome, List<EmbeddedChunk> embedded) {
			this.code = code;
			this.outcome = outcome;
			this.embedded = embedded;
		}

		/**
		 * Deletes the current chunks of the document and saves the new ones, in one
		 * transaction.
		 *
		 * @return what happened and how many chunks were saved
		 * @throws IngestionException if the chunks cannot be saved
		 */
		public IngestionReport save() {
			if (outcome != IngestionOutcome.STORED) {
				logSkipped(code, IngestionStep.SAVE, outcome);
				return new IngestionReport(code, outcome, 0);
			}
			int saved = step(code, IngestionStep.SAVE, () -> transaction.execute(status -> replaceChunks()));
			return new IngestionReport(code, outcome, saved);
		}

		/**
		 * Replaces the chunks of the document, inside the transaction.
		 *
		 * @return the number of saved chunks
		 */
		private int replaceChunks() {
			Document document = documents.findByCode(code).orElseThrow();
			chunks.deleteByDocument(document);
			List<DocumentChunk> entities = new ArrayList<>();
			for (int position = 0; position < embedded.size(); position++) {
				EmbeddedChunk item = embedded.get(position);
				entities.add(new DocumentChunk(document, position, item.chunk().section(), item.chunk().text(),
						item.tokenCount(), item.embedding()));
			}
			chunks.saveAll(entities);
			return entities.size();
		}

	}

	/**
	 * A chunk with its embedding, before it is saved.
	 *
	 * @param chunk chunk of the document
	 * @param tokenCount tokens of the embedded text
	 * @param embedding normalized embedding
	 */
	private record EmbeddedChunk(Chunk chunk, int tokenCount, float[] embedding) {
	}

}
