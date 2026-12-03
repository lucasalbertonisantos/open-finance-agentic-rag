package com.openfinance.assistant.service;

import java.util.List;

import com.openfinance.assistant.config.AnswerProperties;
import com.openfinance.assistant.entity.Document;
import com.openfinance.assistant.model.Passage;
import com.openfinance.assistant.repository.DocumentChunkRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Finds the passages of the active documents closest to a question, by the cosine distance of
 * their embeddings.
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
	 * @return the passages, closest first; empty if no document is active
	 */
	@Transactional(readOnly = true)
	public List<Passage> search(String question) {
		return chunks.findNearest(embeddings.embedQuery(question), properties.topK()).stream().map(chunk -> {
			Document document = chunk.getDocument();
			return new Passage(document.getCode(), document.getName(), document.getVersion(), chunk.getSection(),
					chunk.getText());
		}).toList();
	}

}
