package com.openfinance.assistant.model;

import java.util.List;

/**
 * Passages found for a question.
 *
 * @param results passages with their similarity, closest first
 */
public record SearchResult(List<ScoredPassage> results) {

	/**
	 * Gives the passages, closest first.
	 *
	 * @return the passages
	 */
	public List<Passage> passages() {
		return results.stream().map(ScoredPassage::passage).toList();
	}

	/**
	 * Gives the similarity of the closest passage.
	 *
	 * @return the similarity, or {@code null} when there are no passages
	 */
	public Double bestSimilarity() {
		return results.isEmpty() ? null : results.getFirst().similarity();
	}

}
