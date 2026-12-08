package com.openfinance.assistant.model;

import java.util.List;

/**
 * Passages found for a question.
 *
 * @param results passages with their similarity, in the order of the search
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
	 * Gives the largest similarity among the passages. In the hybrid search the first passage is
	 * not always the most similar.
	 *
	 * @return the similarity, or {@code null} when there are no passages
	 */
	public Double bestSimilarity() {
		return results.stream().map(ScoredPassage::similarity).max(Double::compare).orElse(null);
	}

}
