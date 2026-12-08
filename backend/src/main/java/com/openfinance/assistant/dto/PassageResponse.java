package com.openfinance.assistant.dto;

import com.openfinance.assistant.model.ScoredPassage;

/**
 * A passage found by a search.
 *
 * @param document code of the document
 * @param documentName name of the document
 * @param version version of the document
 * @param section section of the passage
 * @param similarity cosine similarity to the question, from -1 to 1
 * @param vectorRank place in the search by embeddings, or {@code null} if not among the
 *        candidates
 * @param keywordRank place in the search by keywords, or {@code null} if not found by it
 * @param text text of the passage
 */
public record PassageResponse(String document, String documentName, String version, String section,
		double similarity, Integer vectorRank, Integer keywordRank, String text) {

	/**
	 * Creates the response from a passage.
	 *
	 * @param found passage and its similarity
	 * @return the response
	 */
	public static PassageResponse of(ScoredPassage found) {
		return new PassageResponse(found.passage().documentCode(), found.passage().documentName(),
				found.passage().version(), found.passage().section(), found.similarity(), found.vectorRank(),
				found.keywordRank(), found.passage().text());
	}

}
