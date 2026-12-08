package com.openfinance.assistant.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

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
import com.openfinance.assistant.repository.DocumentChunkRepository.NeighborPart;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Finds the passages of the active documents for a question. By default it is the hybrid
 * search: the passages closest by embedding and the ones with the words of the question,
 * combined by Reciprocal Rank Fusion. The vector search alone stays available, to compare them.
 * <p>
 * The passages sent to the model also bring the parts next to them of the sections split in
 * parts, since the facts of a question may continue in a part the search did not choose.
 */
@Service
@RequiredArgsConstructor
public class PassageSearchService {

	private final EmbeddingService embeddings;

	private final DocumentChunkRepository chunks;

	private final AnswerProperties answerProperties;

	private final SearchProperties searchProperties;

	/**
	 * Finds the passages sent to the model, with the configured number and mode, and the parts
	 * next to them of the sections split in parts.
	 *
	 * @param question question of the user
	 * @return the passages, best first, each with its neighbor parts in the order of the
	 *         document; none if no document is active
	 */
	public SearchResult search(String question) {
		float[] embedding = embeddings.embedQuery(question);
		List<NearestPassage> found = find(question, embedding, answerProperties.topK(), null, SearchTuning.NONE);
		return toResult(withNeighborParts(found, embedding));
	}

	/**
	 * Finds the passages of a question, as ranked by the search, without neighbor parts.
	 *
	 * @param question question of the user
	 * @param limit largest number of passages, or {@code null} for the configured number
	 * @param mode how to search, or {@code null} for the configured mode
	 * @param tuning settings of the hybrid search to try instead of the configured ones
	 * @return the passages, best first; none if no document is active
	 */
	public SearchResult search(String question, Integer limit, SearchMode mode, SearchTuning tuning) {
		int size = limit == null ? answerProperties.topK() : limit;
		return toResult(find(question, embeddings.embedQuery(question), size, mode, tuning));
	}

	/**
	 * Runs the chosen search.
	 *
	 * @param question question of the user
	 * @param embedding embedding of the question
	 * @param size largest number of passages
	 * @param mode how to search, or {@code null} for the configured mode
	 * @param tuning settings of the hybrid search to try
	 * @return the passages, best first
	 */
	private List<NearestPassage> find(String question, float[] embedding, int size, SearchMode mode,
			SearchTuning tuning) {
		return (mode == null ? searchProperties.mode() : mode) == SearchMode.VECTOR
				? chunks.findNearestPassages(embedding, size)
				: chunks.findHybridPassages(embedding, question, size, hybridSettings(size, tuning));
	}

	/**
	 * Adds to each passage found the parts next to it of its section, when the section is split in
	 * parts. Each passage keeps its place, with its parts before or after it in the order of the
	 * document; a part already added is not repeated, and at most the configured number of parts
	 * is added.
	 *
	 * @param found passages found, best first
	 * @param embedding embedding of the question, for the similarity of the parts
	 * @return the passages with their neighbor parts
	 */
	private List<NearestPassage> withNeighborParts(List<NearestPassage> found, float[] embedding) {
		if (found.isEmpty() || searchProperties.neighborParts() == 0) {
			return found;
		}
		Map<Long, List<NeighborPart>> neighbors = chunks
			.findNeighborParts(embedding, found.stream().map(NearestPassage::getId).toList(),
					searchProperties.neighborParts())
			.stream()
			.collect(Collectors.groupingBy(NeighborPart::getNeighborOf));
		List<NearestPassage> expanded = new ArrayList<>();
		Set<Long> added = new HashSet<>();
		int extra = 0;
		for (NearestPassage passage : found) {
			List<NearestPassage> section = new ArrayList<>(neighbors.getOrDefault(passage.getId(), List.of()));
			section.add(passage);
			section.sort(Comparator.comparing(NearestPassage::getPosition));
			for (NearestPassage part : section) {
				boolean neighbor = part != passage;
				boolean allowed = !neighbor || extra < searchProperties.maxExtraParts();
				if (allowed && added.add(part.getId())) {
					expanded.add(part);
					extra += neighbor ? 1 : 0;
				}
			}
		}
		return expanded;
	}

	/**
	 * Turns the passages found by the database into the result of the search.
	 *
	 * @param found passages found
	 * @return the passages with their similarities and places
	 */
	private SearchResult toResult(List<NearestPassage> found) {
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
