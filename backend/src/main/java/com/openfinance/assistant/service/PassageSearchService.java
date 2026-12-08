package com.openfinance.assistant.service;

import java.util.List;

import com.openfinance.assistant.config.AnswerProperties;
import com.openfinance.assistant.model.Passage;
import com.openfinance.assistant.model.ScoredPassage;
import com.openfinance.assistant.model.SearchResult;
import com.openfinance.assistant.repository.DocumentChunkRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Finds the passages of the active documents closest to a question, by the cosine distance of
 * their embeddings, with the similarity of each one. The similarity of the closest passage is
 * kept to calibrate later a minimum below which the model would not be called.
 */
@Service
@RequiredArgsConstructor
public class PassageSearchService {

	private final EmbeddingService embeddings;

	private final DocumentChunkRepository chunks;

	private final AnswerProperties properties;

	/**
	 * Finds the configured number of passages closest to a question.
	 *
	 * @param question question of the user
	 * @return the passages, closest first; none if no document is active
	 */
	public SearchResult search(String question) {
		return search(question, properties.topK());
	}

	/**
	 * Finds the passages closest to a question.
	 *
	 * @param question question of the user
	 * @param limit largest number of passages
	 * @return the passages, closest first; none if no document is active
	 */
	public SearchResult search(String question, int limit) {
		List<ScoredPassage> results = chunks.findNearestPassages(embeddings.embedQuery(question), limit)
			.stream()
			.map(found -> new ScoredPassage(new Passage(found.getDocumentCode(), found.getDocumentName(),
					found.getVersion(), found.getSection(), found.getText()), 1 - found.getDistance()))
			.toList();
		return new SearchResult(results);
	}

}
