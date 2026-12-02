package com.openfinance.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.List;

import com.openfinance.assistant.TestcontainersConfiguration;
import com.openfinance.assistant.entity.Document;
import com.openfinance.assistant.entity.DocumentChunk;
import com.openfinance.assistant.entity.DocumentStatus;
import com.openfinance.assistant.model.IngestionOutcome;
import com.openfinance.assistant.model.IngestionReport;
import com.openfinance.assistant.repository.DocumentChunkRepository;
import com.openfinance.assistant.repository.DocumentRepository;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

/**
 * End-to-end test of the update of a real document: the PDF of the Resolução Conjunta nº
 * 1/2020 is served by a local HTTP server and goes through every step, with the real model and
 * PostgreSQL with pgvector. It requires Docker and the model file, so it runs in the CI. The
 * changes are rolled back.
 */
@Tag("integration")
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DocumentUpdateServiceTests {

	private static final String CODE = "RES_CONJ_1";

	@Autowired
	private DocumentUpdateService service;

	@Autowired
	private DocumentRepository documents;

	@Autowired
	private DocumentChunkRepository chunks;

	@Autowired
	private EmbeddingService embeddings;

	private HttpServer server;

	private Document document;

	/**
	 * Serves the PDF of the regulation and points the document to it.
	 *
	 * @throws IOException if the server cannot start
	 */
	@BeforeEach
	void serveThePdf() throws IOException {
		byte[] pdf = SampleDocument.JOINT_RESOLUTION_1.pdf();
		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/regulation.pdf", exchange -> {
			exchange.sendResponseHeaders(200, pdf.length);
			try (OutputStream output = exchange.getResponseBody()) {
				output.write(pdf);
			}
		});
		server.start();
		document = documents.findByCode(CODE).orElseThrow();
		document.setDownloadUrl("http://127.0.0.1:" + server.getAddress().getPort() + "/regulation.pdf");
	}

	/**
	 * Stops the local server.
	 */
	@AfterEach
	void stopServer() {
		server.stop(0);
	}

	/**
	 * Checks that the first update stores the text and saves every chunk with a normalized
	 * embedding within the token limit, in document order.
	 */
	@Test
	void savesTheChunksWithTheirEmbeddings() {
		IngestionReport report = service.update(CODE);

		List<DocumentChunk> saved = chunks.findByDocumentOrderByPosition(document);
		assertThat(report.outcome()).isEqualTo(IngestionOutcome.STORED);
		assertThat(report.savedChunks()).isEqualTo(saved.size()).isGreaterThan(70);
		assertThat(document.getExtractedText()).contains("Art. 55");
		assertThat(saved.getFirst().getSection()).isEqualTo("Preamble");
		assertThat(saved).allSatisfy(chunk -> {
			assertThat(chunk.getEmbedding()).hasSize(384);
			assertThat(length(chunk.getEmbedding())).isCloseTo(1.0, within(1e-3));
			assertThat(chunk.getTokenCount()).isBetween(1, 400);
		});
	}

	/**
	 * Checks that a second update with the same file keeps the chunks.
	 */
	@Test
	void keepsTheChunksWhenTheFileDidNotChange() {
		int first = service.update(CODE).savedChunks();

		IngestionReport second = service.update(CODE);

		assertThat(second).isEqualTo(new IngestionReport(CODE, IngestionOutcome.UNCHANGED, 0));
		assertThat(chunks.findByDocumentOrderByPosition(document)).hasSize(first);
	}

	/**
	 * Checks the whole way of a question: after the update, a question about revoking consent
	 * finds a passage about revocation among the closest ones. Saving the chunks clears the
	 * persistence context, so the document is read again before it is activated.
	 */
	@Test
	void findsThePassagesThatAnswerAQuestion() {
		service.update(CODE);
		documents.findByCode(CODE).orElseThrow().setStatus(DocumentStatus.ACTIVE);
		documents.flush();

		List<DocumentChunk> nearest = chunks.findNearest(embeddings.embedQuery("Como o cliente revoga o consentimento?"),
				3);

		assertThat(nearest).hasSize(3)
			.anySatisfy(chunk -> assertThat(chunk.getText().toLowerCase()).contains("revoga"));
	}

	/**
	 * Calculates the length of a vector.
	 *
	 * @param vector vector to measure
	 * @return the length
	 */
	private static double length(float[] vector) {
		double squares = 0;
		for (float value : vector) {
			squares += value * value;
		}
		return Math.sqrt(squares);
	}

}
