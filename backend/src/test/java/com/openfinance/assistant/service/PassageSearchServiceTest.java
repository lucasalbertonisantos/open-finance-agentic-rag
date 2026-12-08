package com.openfinance.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import com.openfinance.assistant.AnswerFixtures;
import com.openfinance.assistant.model.ScoredPassage;
import com.openfinance.assistant.model.SearchResult;
import com.openfinance.assistant.repository.DocumentChunkRepository;
import com.openfinance.assistant.repository.DocumentChunkRepository.NearestPassage;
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
	 * each distance becomes a similarity.
	 */
	@Test
	void findsTheClosestPassages() {
		float[] embedding = { 0.6f, 0.8f };
		when(embeddings.embedQuery("Qual o prazo?")).thenReturn(embedding);
		NearestPassage found = mock(NearestPassage.class);
		when(found.getDocumentCode()).thenReturn("RES_CONJ_1");
		when(found.getDocumentName()).thenReturn("Resolução Conjunta nº 1/2020");
		when(found.getVersion()).thenReturn("v10");
		when(found.getSection()).thenReturn("Art. 10");
		when(found.getText()).thenReturn("O consentimento deve ter prazo de validade compatível com as finalidades.");
		when(found.getDistance()).thenReturn(0.125);
		when(chunks.findNearestPassages(embedding, 8)).thenReturn(List.of(found));

		SearchResult result = service.search("Qual o prazo?");

		assertThat(result.results()).containsExactly(new ScoredPassage(AnswerFixtures.CONSENT, 0.875));
		assertThat(result.passages()).containsExactly(AnswerFixtures.CONSENT);
		assertThat(result.bestSimilarity()).isEqualTo(0.875);
	}

	/**
	 * Checks that the number of passages can be chosen.
	 */
	@Test
	void findsTheChosenNumberOfPassages() {
		float[] embedding = { 1f, 0f };
		when(embeddings.embedQuery("Qual o prazo?")).thenReturn(embedding);
		when(chunks.findNearestPassages(embedding, 20)).thenReturn(List.of());

		assertThat(service.search("Qual o prazo?", 20).results()).isEmpty();
	}

	/**
	 * Checks that, without active documents, there is no passage and no similarity.
	 */
	@Test
	void findsNothingWithoutActiveDocuments() {
		float[] embedding = { 1f, 0f };
		when(embeddings.embedQuery("Qual o prazo?")).thenReturn(embedding);
		when(chunks.findNearestPassages(embedding, 8)).thenReturn(List.of());

		SearchResult result = service.search("Qual o prazo?");

		assertThat(result.passages()).isEmpty();
		assertThat(result.bestSimilarity()).isNull();
	}

}
