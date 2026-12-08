package com.openfinance.assistant.model;

/**
 * A passage found for a question, with how close it is to the question and its place in each
 * search.
 *
 * @param passage the passage
 * @param similarity cosine similarity to the question, from -1 to 1
 * @param vectorRank place in the search by embeddings, from 1; {@code null} if not among the
 *        candidates
 * @param keywordRank place in the search by keywords, from 1; {@code null} if not found by it or
 *        when only the embeddings were used
 */
public record ScoredPassage(Passage passage, double similarity, Integer vectorRank, Integer keywordRank) {

	/**
	 * Creates a passage found without the places in each search.
	 *
	 * @param passage the passage
	 * @param similarity cosine similarity to the question
	 */
	public ScoredPassage(Passage passage, double similarity) {
		this(passage, similarity, null, null);
	}

}
