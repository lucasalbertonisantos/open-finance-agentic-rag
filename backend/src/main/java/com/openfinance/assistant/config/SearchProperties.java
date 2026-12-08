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
 */
@ConfigurationProperties("openfinance.search")
public record SearchProperties(SearchMode mode, int candidates, int rrfK) {
}
