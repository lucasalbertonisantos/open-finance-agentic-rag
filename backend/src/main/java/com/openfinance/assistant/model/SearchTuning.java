package com.openfinance.assistant.model;

/**
 * Settings of the hybrid search that an administrator tries instead of the configured ones, to
 * calibrate them by the evaluation without a new deploy. Each empty value keeps the configured
 * one.
 *
 * @param keywordWeight weight of the keyword list in the fusion, or {@code null}
 * @param maxTermFrequency largest share of the passages that may contain a searched word, or
 *        {@code null}
 * @param keywordNormalization compensation of the length of the passages, or {@code null}
 */
public record SearchTuning(Double keywordWeight, Double maxTermFrequency, Integer keywordNormalization) {

	/** No change: the configured settings. */
	public static final SearchTuning NONE = new SearchTuning(null, null, null);

}
