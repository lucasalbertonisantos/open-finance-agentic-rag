package com.openfinance.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import com.openfinance.assistant.AnswerFixtures;
import com.openfinance.assistant.config.SearchProperties;
import com.openfinance.assistant.model.HybridSettings;
import com.openfinance.assistant.model.Passage;
import com.openfinance.assistant.model.ScoredPassage;
import com.openfinance.assistant.model.SearchMode;
import com.openfinance.assistant.model.SearchResult;
import com.openfinance.assistant.model.SearchTuning;
import com.openfinance.assistant.repository.DocumentChunkRepository;
import com.openfinance.assistant.repository.DocumentChunkRepository.NearestPassage;
import com.openfinance.assistant.repository.DocumentChunkRepository.NeighborPart;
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
			AnswerFixtures.properties(), settings(1, 8));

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
				new SearchProperties(SearchMode.HYBRID, 10, 60, 0.5, 0.1, 1, 1, 8));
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
	 * Checks that the passages sent to the model bring the parts next to them of their sections,
	 * in the order of the document, each passage keeping its place.
	 */
	@Test
	void bringsTheOtherPartsOfTheSectionsFound() {
		List<NearestPassage> found = List.of(part(1, 5, "5.1.1 (part 2 of 3)"), part(2, 20, "Art. 3º"));
		List<NeighborPart> neighbors = List.of(neighbor(1, 3, 4, "5.1.1 (part 1 of 3)"),
				neighbor(1, 4, 6, "5.1.1 (part 3 of 3)"));
		when(embeddings.embedQuery(QUESTION)).thenReturn(embedding);
		when(chunks.findHybridPassages(embedding, QUESTION, 8, CONFIGURED)).thenReturn(found);
		when(chunks.findNeighborParts(embedding, List.of(1L, 2L), 1)).thenReturn(neighbors);

		assertThat(service.search(QUESTION).passages()).extracting(Passage::section)
			.containsExactly("5.1.1 (part 1 of 3)", "5.1.1 (part 2 of 3)", "5.1.1 (part 3 of 3)", "Art. 3º");
	}

	/**
	 * Checks that no more than the configured number of parts is added, and that a part found
	 * by the search and next to another one is not repeated.
	 */
	@Test
	void addsEachPartOnceUpToTheLimit() {
		PassageSearchService limited = new PassageSearchService(embeddings, chunks, AnswerFixtures.properties(),
				settings(1, 1));
		List<NearestPassage> found = List.of(part(1, 5, "5.1 (part 1 of 3)"), part(2, 6, "5.1 (part 2 of 3)"));
		List<NeighborPart> neighbors = List.of(neighbor(1, 2, 6, "5.1 (part 2 of 3)"),
				neighbor(2, 1, 5, "5.1 (part 1 of 3)"), neighbor(2, 3, 7, "5.1 (part 3 of 3)"));
		when(embeddings.embedQuery(QUESTION)).thenReturn(embedding);
		when(chunks.findHybridPassages(embedding, QUESTION, 8, CONFIGURED)).thenReturn(found);
		when(chunks.findNeighborParts(embedding, List.of(1L, 2L), 1)).thenReturn(neighbors);

		// Part 2 is added as the neighbor of part 1, which uses the only extra part allowed
		assertThat(limited.search(QUESTION).passages()).extracting(Passage::section)
			.containsExactly("5.1 (part 1 of 3)", "5.1 (part 2 of 3)");
	}

	/**
	 * Checks that the neighbor parts are not searched when turned off, nor in the search of the
	 * administrators, which shows the ranking of the search.
	 */
	@Test
	void doesNotBringPartsWhenOffOrForTheAdministrators() {
		PassageSearchService off = new PassageSearchService(embeddings, chunks, AnswerFixtures.properties(),
				settings(0, 8));
		List<NearestPassage> found = List.of(part(1, 5, "5.1 (part 1 of 3)"));
		when(embeddings.embedQuery(QUESTION)).thenReturn(embedding);
		when(chunks.findHybridPassages(eq(embedding), eq(QUESTION), anyInt(), any())).thenReturn(found);

		assertThat(off.search(QUESTION).passages()).hasSize(1);
		assertThat(service.search(QUESTION, 20, SearchMode.HYBRID, SearchTuning.NONE).passages()).hasSize(1);
		verify(chunks, never()).findNeighborParts(any(), any(), anyInt());
	}

	/**
	 * Creates the configured settings with a number of neighbor parts.
	 *
	 * @param neighborParts parts before and after each passage
	 * @param maxExtraParts largest number of parts added
	 * @return the settings
	 */
	private static SearchProperties settings(int neighborParts, int maxExtraParts) {
		return new SearchProperties(SearchMode.HYBRID, 50, 60, 0.5, 0.1, 1, neighborParts, maxExtraParts);
	}

	/**
	 * Mocks a passage found by the search.
	 *
	 * @param id id of the chunk
	 * @param position position of the chunk in its document
	 * @param section section of the passage
	 * @return the passage
	 */
	private NearestPassage part(long id, int position, String section) {
		return describe(mock(NearestPassage.class), id, position, section);
	}

	/**
	 * Mocks a part next to a passage found.
	 *
	 * @param neighborOf id of the passage found
	 * @param id id of the chunk
	 * @param position position of the chunk in its document
	 * @param section section of the part
	 * @return the part
	 */
	private NeighborPart neighbor(long neighborOf, long id, int position, String section) {
		NeighborPart part = describe(mock(NeighborPart.class), id, position, section);
		when(part.getNeighborOf()).thenReturn(neighborOf);
		return part;
	}

	/**
	 * Gives a mocked passage its id, position and section, and the rest of a passage.
	 *
	 * @param <T> type of the passage
	 * @param passage mocked passage
	 * @param id id of the chunk
	 * @param position position of the chunk
	 * @param section section of the passage
	 * @return the passage
	 */
	private <T extends NearestPassage> T describe(T passage, long id, int position, String section) {
		when(passage.getId()).thenReturn(id);
		when(passage.getPosition()).thenReturn(position);
		when(passage.getDocumentCode()).thenReturn("MANUAL_APIS");
		when(passage.getDocumentName()).thenReturn("Manual de APIs");
		when(passage.getVersion()).thenReturn("v1");
		when(passage.getSection()).thenReturn(section);
		when(passage.getText()).thenReturn("Texto de " + section);
		when(passage.getDistance()).thenReturn(0.2);
		return passage;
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
		when(found.getId()).thenReturn(1L);
		when(found.getPosition()).thenReturn(0);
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
