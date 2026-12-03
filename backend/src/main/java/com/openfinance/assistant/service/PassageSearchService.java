package com.openfinance.assistant.service;

import java.util.List;

import com.openfinance.assistant.config.AnswerProperties;
import com.openfinance.assistant.entity.Document;
import com.openfinance.assistant.model.Passage;
import com.openfinance.assistant.model.SearchResult;
import com.openfinance.assistant.repository.DocumentChunkRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Finds the passages of the active documents closest to a question, by the cosine distance of
 * their embeddings. It also gives the similarity of the closest one, kept to calibrate later a
 * minimum below which the model would not be called.
 */
@Service
@RequiredArgsConstructor
public class PassageSearchService {

	private final EmbeddingService embeddings;

	private final DocumentChunkRepository chunks;

	private final AnswerProperties properties;

	/**
	 * Finds the passages closest to a question.
	 *
	 * @param question question of the user
	 * @return the passages, closest first, and the similarity of the closest one; no passages if
	 *         no document is active
	 */
	@Transactional(readOnly = true)
	public SearchResult search(String question) {
		float[] embedding = embeddings.embedQuery(question);
		List<Passage> passages = chunks.findNearest(embedding, properties.topK()).stream().map(chunk -> {
			Document document = chunk.getDocument();
			return new Passage(document.getCode(), document.getName(), document.getVersion(), chunk.getSection(),
					chunk.getText());
		}).toList();
		if (passages.isEmpty()) {
			return new SearchResult(passages, null);
		}
		return new SearchResult(passages, 1 - chunks.findSmallestDistance(embedding));
	}

}
