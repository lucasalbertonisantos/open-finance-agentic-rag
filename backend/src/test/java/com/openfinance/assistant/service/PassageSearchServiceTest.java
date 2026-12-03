package com.openfinance.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import com.openfinance.assistant.AnswerFixtures;
import com.openfinance.assistant.entity.Document;
import com.openfinance.assistant.entity.DocumentChunk;
import com.openfinance.assistant.model.SearchResult;
import com.openfinance.assistant.repository.DocumentChunkRepository;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link PassageSearchService}.
 */
class PassageSearchServiceTest {

	private final EmbeddingService embeddings = mock(EmbeddingService.class);

	private final DocumentChunkRepository chunks = mock(DocumentChunkRepository.class);

	private final PassageSearchService service = new PassageSearchService(embeddings, chunks,
			AnswerFixtures.properties());

	/**
	 * Checks that the question is embedded as a query, the closest chunks become passages and
	 * the distance of the closest one becomes a similarity.
	 */
	@Test
	void findsTheClosestPassages() {
		float[] embedding = { 0.6f, 0.8f };
		when(embeddings.embedQuery("Qual o prazo?")).thenReturn(embedding);
		Document document = mock(Document.class);
		when(document.getCode()).thenReturn("RES_CONJ_1");
		when(document.getName()).thenReturn("Resolução Conjunta nº 1/2020");
		when(document.getVersion()).thenReturn("v10");
		DocumentChunk chunk = mock(DocumentChunk.class);
		when(chunk.getDocument()).thenReturn(document);
		when(chunk.getSection()).thenReturn("Art. 10");
		when(chunk.getText()).thenReturn("O consentimento deve ter prazo de validade compatível com as finalidades.");
		when(chunks.findNearest(embedding, 8)).thenReturn(List.of(chunk));
		when(chunks.findSmallestDistance(embedding)).thenReturn(0.125);

		SearchResult result = service.search("Qual o prazo?");

		assertThat(result.passages()).containsExactly(AnswerFixtures.CONSENT);
		assertThat(result.bestSimilarity()).isEqualTo(0.875);
	}

	/**
	 * Checks that, without active documents, there is no passage and no similarity.
	 */
	@Test
	void findsNothingWithoutActiveDocuments() {
		float[] embedding = { 1f, 0f };
		when(embeddings.embedQuery("Qual o prazo?")).thenReturn(embedding);
		when(chunks.findNearest(embedding, 8)).thenReturn(List.of());

		assertThat(service.search("Qual o prazo?")).isEqualTo(new SearchResult(List.of(), null));
	}

}
