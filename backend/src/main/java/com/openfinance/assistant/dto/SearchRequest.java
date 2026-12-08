package com.openfinance.assistant.dto;

import com.openfinance.assistant.model.SearchMode;
import com.openfinance.assistant.model.SearchTuning;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * A search of passages, without asking the model. The settings of the hybrid search are
 * optional and only for calibration; empty values keep the configured ones.
 *
 * @param question question to search for
 * @param limit largest number of passages; the configured number when empty
 * @param mode {@code HYBRID} or {@code VECTOR}; the configured mode when empty
 * @param keywordWeight weight of the keyword list in the fusion, from 0 to 2
 * @param maxTermFrequency largest share of the passages that may contain a searched word, above
 *        0 and up to 1 (1 searches every word)
 * @param keywordNormalization length compensation of {@code ts_rank_cd}: 0 none, 1 logarithm, 2
 *        length
 */
public record SearchRequest(@NotBlank @Size(max = 2000) String question, @Min(1) @Max(50) Integer limit,
		SearchMode mode, @DecimalMin("0") @DecimalMax("2") Double keywordWeight,
		@DecimalMin(value = "0", inclusive = false) @DecimalMax("1") Double maxTermFrequency,
		@Min(0) @Max(2) Integer keywordNormalization) {

	/**
	 * Gives the settings of the hybrid search to try.
	 *
	 * @return the settings, with empty values for the configured ones
	 */
	public SearchTuning tuning() {
		return new SearchTuning(keywordWeight, maxTermFrequency, keywordNormalization);
	}

}
