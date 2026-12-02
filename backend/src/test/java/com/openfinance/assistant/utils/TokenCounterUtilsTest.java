package com.openfinance.assistant.utils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link TokenCounterUtils}, with the real tokenizer of the project.
 */
class TokenCounterUtilsTest {

	/** Same values as {@code application.properties}. */
	static final String TOKENIZER = "models/multilingual-e5-small/tokenizer.json";

	static final String TOKENIZER_SHA256 = "0b44a9d7b51c3c62626640cda0e2c2f70fdacdc25bbbd68038369d14ebdf4c39";

	static final String PASSAGE_PREFIX = "passage:";

	private static final TokenCounterUtils COUNTER = new TokenCounterUtils(TOKENIZER, TOKENIZER_SHA256, PASSAGE_PREFIX);

	/**
	 * Releases the tokenizer after the tests.
	 */
	@AfterAll
	static void closeCounter() {
		COUNTER.close();
	}

	/**
	 * Checks the count of a sentence, compared with the Hugging Face tokenizers library:
	 * {@code <s> _passage : _O _cliente _pode _re vo gar _o _consenti mento . </s>}.
	 */
	@Test
	void countsLikeTheModel() {
		assertThat(COUNTER.count("O cliente pode revogar o consentimento.")).isEqualTo(14);
	}

	/**
	 * Checks that the count does not stop at the limit of the model.
	 */
	@Test
	void doesNotStopAtTheModelLimit() {
		String text = "consentimento ".repeat(1000);

		assertThat(COUNTER.count(text)).isGreaterThan(1000);
	}

	/**
	 * Checks that a tokenizer with another hash is rejected.
	 */
	@Test
	void rejectsATokenizerWithAnotherHash() {
		assertThatThrownBy(() -> new TokenCounterUtils(TOKENIZER, "0".repeat(64), PASSAGE_PREFIX))
			.isInstanceOf(IllegalStateException.class)
			.hasMessageContaining("Unexpected tokenizer");
	}

	/**
	 * Checks that a missing tokenizer is rejected.
	 */
	@Test
	void rejectsAMissingTokenizer() {
		assertThatThrownBy(() -> new TokenCounterUtils("models/missing/tokenizer.json", TOKENIZER_SHA256, PASSAGE_PREFIX))
			.isInstanceOf(IllegalStateException.class)
			.hasMessageContaining("not found");
	}

}
