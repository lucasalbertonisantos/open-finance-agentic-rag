package com.openfinance.assistant.config;

import com.openfinance.assistant.model.SearchMode;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings of the search of passages, under {@code openfinance.search}.
 *
 * @param mode how the passages are found when the request does not choose
 * @param candidates passages taken from each list (vector and keywords) before combining them
 * @param rrfK constant of the Reciprocal Rank Fusion: each list adds {@code 1 / (rrfK + rank)};
 *        a larger value lowers the advantage of the first places
 * @param keywordWeight weight of the keyword list in the fusion; the vector list weighs 1
 * @param maxTermFrequency largest share of the passages, from 0 to 1, that may contain a word
 *        of the question for it to be searched; more common words, such as "dados", say little
 *        about the subject and are left out (a simple inverse document frequency)
 * @param keywordNormalization how {@code ts_rank_cd} compensates the length of the passages:
 *        0 none, 1 divides by 1 + the logarithm of the length, 2 by the length
 * @param neighborParts parts of a split section taken before and after each passage sent to the
 *        model, so the facts that continue in the next part are not lost; 0 turns it off
 * @param maxExtraParts largest number of such parts added to the passages of a question
 */
@ConfigurationProperties("openfinance.search")
public record SearchProperties(SearchMode mode, int candidates, int rrfK, double keywordWeight,
		double maxTermFrequency, int keywordNormalization, int neighborParts, int maxExtraParts) {
}
