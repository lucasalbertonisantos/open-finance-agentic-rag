package com.openfinance.assistant.model;

import static org.assertj.core.api.Assertions.assertThat;

import com.openfinance.assistant.AnswerFixtures;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link Passage}.
 */
class PassageTest {

	/**
	 * Checks that the title has the section when there is one.
	 */
	@Test
	void namesTheDocumentAndTheSection() {
		assertThat(AnswerFixtures.CONSENT.title()).isEqualTo("Resolução Conjunta nº 1/2020 - Art. 10");
		assertThat(AnswerFixtures.API.title()).isEqualTo("API Consentimentos");
		assertThat(new Passage("A", "Name", "v1", " ", "text").title()).isEqualTo("Name");
	}

}
