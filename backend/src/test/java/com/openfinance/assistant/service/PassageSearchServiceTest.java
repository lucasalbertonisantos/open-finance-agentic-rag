package com.openfinance.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import com.openfinance.assistant.AnswerFixtures;
import com.openfinance.assistant.config.SearchProperties;
import com.openfinance.assistant.model.HybridSettings;
import com.openfinance.assistant.model.ScoredPassage;
import com.openfinance.assistant.model.SearchMode;
import com.openfinance.assistant.model.SearchResult;
import com.openfinance.assistant.model.SearchTuning;
import com.openfinance.assistant.repository.DocumentChunkRepository;
import com.openfinance.assistant.repository.DocumentChunkRepository.NearestPassage;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link PassageSearchService}.
 */
class PassageSearchServiceTest {

	private static final String QUESTION = "Qual o prazo?";

	private final float[] embedding = { 0.6f, 0.8f };

	private final EmbeddingService embeddings = mock(EmbeddingService.class);

	private final DocumentChunkRepository chunks = mock(DocumentChunkRepository.class);

	private static final HybridSettings CONFIGURED = new HybridSettings(50, 60, 0.5, 0.1, 1);

	private final PassageSearchService service = new PassageSearchService(embeddings, chunks,
			AnswerFixtures.properties(), new SearchProperties(SearchMode.HYBRID, 50, 60, 0.5, 0.1, 1));

	/**
	 * Checks that, by default, the hybrid search runs with the configured settings, and that the
	 * passages keep their distance as a similarity and their places in each search.
	 */
	@Test
	void usesTheHybridSearchByDefault() {
		when(embeddings.embedQuery(QUESTION)).thenReturn(embedding);
		NearestPassage found = consent(0.125, 3, 1);
		when(chunks.findHybridPassages(embedding, QUESTION, 8, CONFIGURED)).thenReturn(List.of(found));

		SearchResult result = service.search(QUESTION);

		assertThat(result.results()).containsExactly(new ScoredPassage(AnswerFixtures.CONSENT, 0.875, 3, 1));
		assertThat(result.passages()).containsExactly(AnswerFixtures.CONSENT);
		verify(chunks, never()).findNearestPassages(any(), anyInt());
	}

	/**
	 * Checks that the vector search can be chosen, with a chosen number of passages.
	 */
	@Test
	void usesTheVectorSearchWhenChosen() {
		when(embeddings.embedQuery(QUESTION)).thenReturn(embedding);
		NearestPassage found = consent(0.125, 1, null);
		when(chunks.findNearestPassages(embedding, 20)).thenReturn(List.of(found));

		SearchResult result = service.search(QUESTION, 20, SearchMode.VECTOR, SearchTuning.NONE);

		assertThat(result.results()).containsExactly(new ScoredPassage(AnswerFixtures.CONSENT, 0.875, 1, null));
		verify(chunks, never()).findHybridPassages(any(), anyString(), anyInt(), any());
	}

	/**
	 * Checks that each list gives at least as many candidates as the passages asked.
	 */
	@Test
	void takesEnoughCandidatesForTheLimit() {
		PassageSearchService few = new PassageSearchService(embeddings, chunks, AnswerFixtures.properties(),
				new SearchProperties(SearchMode.HYBRID, 10, 60, 0.5, 0.1, 1));
		when(embeddings.embedQuery(QUESTION)).thenReturn(embedding);
		when(chunks.findHybridPassages(embedding, QUESTION, 30, new HybridSettings(30, 60, 0.5, 0.1, 1)))
			.thenReturn(List.of());

		assertThat(few.search(QUESTION, 30, null, SearchTuning.NONE).results()).isEmpty();
	}

	/**
	 * Checks that the settings tried replace the configured ones, and that the empty ones keep
	 * them.
	 */
	@Test
	void triesOtherSettingsOfTheHybridSearch() {
		when(embeddings.embedQuery(QUESTION)).thenReturn(embedding);
		when(chunks.findHybridPassages(embedding, QUESTION, 8, new HybridSettings(50, 60, 0.3, 0.2, 0)))
			.thenReturn(List.of());
		when(chunks.findHybridPassages(embedding, QUESTION, 8, new HybridSettings(50, 60, 0.5, 0.05, 1)))
			.thenReturn(List.of());

		service.search(QUESTION, null, SearchMode.HYBRID, new SearchTuning(0.3, 0.2, 0));
		service.search(QUESTION, null, null, new SearchTuning(null, 0.05, null));

		verify(chunks).findHybridPassages(embedding, QUESTION, 8, new HybridSettings(50, 60, 0.3, 0.2, 0));
		verify(chunks).findHybridPassages(embedding, QUESTION, 8, new HybridSettings(50, 60, 0.5, 0.05, 1));
	}

	/**
	 * Checks that, without active documents, there is no passage and no similarity.
	 */
	@Test
	void findsNothingWithoutActiveDocuments() {
		when(embeddings.embedQuery(QUESTION)).thenReturn(embedding);
		when(chunks.findHybridPassages(embedding, QUESTION, 8, CONFIGURED)).thenReturn(List.of());

		SearchResult result = service.search(QUESTION);

		assertThat(result.passages()).isEmpty();
		assertThat(result.bestSimilarity()).isNull();
	}

	/**
	 * Checks that the best similarity is the largest one, not the one of the first passage.
	 */
	@Test
	void givesTheLargestSimilarity() {
		SearchResult result = new SearchResult(List.of(new ScoredPassage(AnswerFixtures.CONSENT, 0.80),
				new ScoredPassage(AnswerFixtures.API, 0.90)));

		assertThat(result.bestSimilarity()).isEqualTo(0.90);
	}

	/**
	 * Mocks the passage of the consent found by the database.
	 *
	 * @param distance cosine distance to the question
	 * @param vectorRank place in the search by embeddings
	 * @param keywordRank place in the search by keywords
	 * @return the passage
	 */
	private NearestPassage consent(double distance, Integer vectorRank, Integer keywordRank) {
		NearestPassage found = mock(NearestPassage.class);
		when(found.getDocumentCode()).thenReturn("RES_CONJ_1");
		when(found.getDocumentName()).thenReturn("Resolução Conjunta nº 1/2020");
		when(found.getVersion()).thenReturn("v10");
		when(found.getSection()).thenReturn("Art. 10");
		when(found.getText()).thenReturn("O consentimento deve ter prazo de validade compatível com as finalidades.");
		when(found.getDistance()).thenReturn(distance);
		when(found.getVectorRank()).thenReturn(vectorRank);
		when(found.getKeywordRank()).thenReturn(keywordRank);
		return found;
	}

}
