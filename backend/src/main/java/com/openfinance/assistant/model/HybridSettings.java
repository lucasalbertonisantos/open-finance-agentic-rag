package com.openfinance.assistant.model;

/**
 * Settings of one hybrid search: the configured ones, or the ones an administrator tries.
 *
 * @param candidates passages taken from each list before combining them
 * @param rrfK constant of the Reciprocal Rank Fusion
 * @param keywordWeight weight of the keyword list in the fusion; the vector list weighs 1
 * @param maxTermFrequency largest share of the passages that may contain a searched word
 * @param keywordNormalization compensation of the length of the passages by {@code ts_rank_cd}
 */
public record HybridSettings(int candidates, int rrfK, double keywordWeight, double maxTermFrequency,
		int keywordNormalization) {
}
