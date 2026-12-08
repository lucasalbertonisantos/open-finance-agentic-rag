package com.openfinance.assistant;

import java.util.List;

import com.openfinance.assistant.config.AnswerProperties;
import com.openfinance.assistant.config.AnswerProperties.ModelTier;
import com.openfinance.assistant.model.Passage;

/**
 * Settings and passages for the unit tests of the answers.
 */
public final class AnswerFixtures {

	/** First tier: one question. */
	public static final String OPUS = "claude-opus-5-5";

	/** Second tier: five questions. */
	public static final String SONNET = "claude-sonnet-5-5";

	/** Last tier: the remaining questions. */
	public static final String HAIKU = "claude-haiku-5-5";

	/** A passage of the Joint Resolution 1. */
	public static final Passage CONSENT = new Passage("RES_CONJ_1", "Resolução Conjunta nº 1/2020", "v10",
			"Art. 10", "O consentimento deve ter prazo de validade compatível com as finalidades.");

	/** A passage of the consents API, without section. */
	public static final Passage API = new Passage("API_CONSENTS", "API Consentimentos", "3.2.0", null,
			"POST /consents cria um consentimento.");

	private AnswerFixtures() {
	}

	/**
	 * Creates the default settings of the answers.
	 *
	 * @return the settings
	 */
	public static AnswerProperties properties() {
		return new AnswerProperties(
				List.of(new ModelTier(OPUS, 1), new ModelTier(SONNET, 5), new ModelTier(HAIKU, null)),
				List.of(OPUS, SONNET, HAIKU), HAIKU, 8, 4096, "medium");
	}

}
