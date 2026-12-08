package com.openfinance.assistant.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings of the answers, under {@code openfinance.answer}.
 *
 * @param tiers models used in order as the questions of the month grow; the last one has no
 *        limit
 * @param allowedModels models an administrator can choose for a question
 * @param adminModel model of the questions of administrators that do not choose one; the
 *        cheapest, so their tests do not spend the tiers' better models
 * @param topK passages of the documents sent with each question
 * @param maxTokens largest answer, in tokens
 * @param effort effort of the model: {@code low}, {@code medium}, {@code high}, {@code xhigh}
 *        or {@code max}
 */
@ConfigurationProperties("openfinance.answer")
public record AnswerProperties(List<ModelTier> tiers, List<String> allowedModels, String adminModel, int topK,
		int maxTokens, String effort) {

	/**
	 * A model and how many questions of the month it answers before the next one.
	 *
	 * @param model id of the model
	 * @param questions questions it answers, or {@code null} for all the remaining ones
	 */
	public record ModelTier(String model, Integer questions) {
	}

}
