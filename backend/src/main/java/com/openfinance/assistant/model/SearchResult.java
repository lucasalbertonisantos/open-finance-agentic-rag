package com.openfinance.assistant.model;

import java.util.List;

/**
 * Passages found for a question.
 *
 * @param passages passages, closest first
 * @param bestSimilarity cosine similarity of the closest passage, from -1 to 1, or {@code null}
 *        when there are no passages
 */
public record SearchResult(List<Passage> passages, Double bestSimilarity) {
}
