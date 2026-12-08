package com.openfinance.assistant.service;

import java.util.List;

import com.openfinance.assistant.config.AnswerProperties;
import com.openfinance.assistant.config.SearchProperties;
import com.openfinance.assistant.model.HybridSettings;
import com.openfinance.assistant.model.Passage;
import com.openfinance.assistant.model.ScoredPassage;
import com.openfinance.assistant.model.SearchMode;
import com.openfinance.assistant.model.SearchResult;
import com.openfinance.assistant.model.SearchTuning;
import com.openfinance.assistant.repository.DocumentChunkRepository;
import com.openfinance.assistant.repository.DocumentChunkRepository.NearestPassage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Finds the passages of the active documents for a question. By default it is the hybrid
 * search: the passages closest by embedding and the ones with the words of the question,
 * combined by Reciprocal Rank Fusion. The vector search alone stays available, to compare them.
 */
@Service
@RequiredArgsConstructor
public class PassageSearchService {

	private final EmbeddingService embeddings;

	private final DocumentChunkRepository chunks;

	private final AnswerProperties answerProperties;

	private final SearchProperties searchProperties;

	/**
	 * Finds the passages sent to the model, with the configured number and mode.
	 *
	 * @param question question of the user
	 * @return the passages, best first; none if no document is active
	 */
	public SearchResult search(String question) {
		return search(question, null, null, SearchTuning.NONE);
	}

	/**
	 * Finds the passages of a question.
	 *
	 * @param question question of the user
	 * @param limit largest number of passages, or {@code null} for the configured number
	 * @param mode how to search, or {@code null} for the configured mode
	 * @param tuning settings of the hybrid search to try instead of the configured ones
	 * @return the passages, best first; none if no document is active
	 */
	public SearchResult search(String question, Integer limit, SearchMode mode, SearchTuning tuning) {
		int size = limit == null ? answerProperties.topK() : limit;
		float[] embedding = embeddings.embedQuery(question);
		List<NearestPassage> found = (mode == null ? searchProperties.mode() : mode) == SearchMode.VECTOR
				? chunks.findNearestPassages(embedding, size)
				: chunks.findHybridPassages(embedding, question, size, hybridSettings(size, tuning));
		return new SearchResult(found.stream().map(this::toScoredPassage).toList());
	}

	/**
	 * Combines the configured settings with the ones tried. Each list gives at least as many
	 * candidates as the passages asked.
	 *
	 * @param size number of passages asked
	 * @param tuning settings tried; empty values keep the configured ones
	 * @return the settings of the search
	 */
	private HybridSettings hybridSettings(int size, SearchTuning tuning) {
		return new HybridSettings(Math.max(size, searchProperties.candidates()), searchProperties.rrfK(),
				tuning.keywordWeight() == null ? searchProperties.keywordWeight() : tuning.keywordWeight(),
				tuning.maxTermFrequency() == null ? searchProperties.maxTermFrequency() : tuning.maxTermFrequency(),
				tuning.keywordNormalization() == null ? searchProperties.keywordNormalization()
						: tuning.keywordNormalization());
	}

	/**
	 * Turns a passage found by the database into a passage with its similarity.
	 *
	 * @param found passage found
	 * @return the passage with its similarity and places
	 */
	private ScoredPassage toScoredPassage(NearestPassage found) {
		Passage passage = new Passage(found.getDocumentCode(), found.getDocumentName(), found.getVersion(),
				found.getSection(), found.getText());
		return new ScoredPassage(passage, 1 - found.getDistance(), found.getVectorRank(), found.getKeywordRank());
	}

}
