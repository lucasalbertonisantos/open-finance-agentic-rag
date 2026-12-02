package com.openfinance.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import java.nio.file.Path;
import java.time.Duration;

import com.openfinance.assistant.service.EmbeddingService.EmbeddingSettings;
import com.openfinance.assistant.utils.ModelFileUtils;
import com.openfinance.assistant.utils.TokenCounterUtils;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link EmbeddingService} that do not need the model file. The tests with the
 * real model are in {@code EmbeddingServiceModelTests}.
 */
class EmbeddingServiceTest {

	private static final TokenCounterUtils TOKENIZER = new TokenCounterUtils(
			"models/multilingual-e5-small/tokenizer.json",
			"0b44a9d7b51c3c62626640cda0e2c2f70fdacdc25bbbd68038369d14ebdf4c39", "passage:");

	/**
	 * Releases the tokenizer after the tests.
	 */
	@AfterAll
	static void closeTokenizer() {
		TOKENIZER.close();
	}

	/**
	 * Checks that only the vectors of real tokens are averaged.
	 */
	@Test
	void averagesOnlyRealTokens() {
		float[][] tokenVectors = { { 1, 2 }, { 3, 4 }, { 100, 100 } };

		float[] average = EmbeddingService.meanPool(tokenVectors, new long[] { 1, 1, 0 });

		assertThat(average).containsExactly(2, 3);
	}

	/**
	 * Checks that a vector is scaled to length 1, keeping its direction.
	 */
	@Test
	void normalizesToLengthOne() {
		float[] normalized = EmbeddingService.normalize(new float[] { 3, 4 });

		assertThat(normalized[0]).isCloseTo(0.6f, within(1e-6f));
		assertThat(normalized[1]).isCloseTo(0.8f, within(1e-6f));
	}

	/**
	 * Checks that a vector of zeros is kept, instead of dividing by zero.
	 */
	@Test
	void keepsAVectorOfZeros() {
		assertThat(EmbeddingService.normalize(new float[] { 0, 0 })).containsExactly(0, 0);
	}

	/**
	 * Checks that a text longer than the model accepts is rejected before the model is
	 * loaded.
	 */
	@Test
	void rejectsATextLongerThanTheModelAccepts() {
		ModelFileUtils modelFiles = mock(ModelFileUtils.class);
		EmbeddingSettings settings = new EmbeddingSettings("https://example.org/model.onnx", "0".repeat(64),
				Path.of("unused"), Duration.ofMinutes(1), "passage:", "query:", 5);
		EmbeddingService service = new EmbeddingService(TOKENIZER, modelFiles, settings);

		assertThatThrownBy(() -> service.embedPassage("O cliente pode revogar o consentimento."))
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("the model accepts 5");
		verifyNoInteractions(modelFiles);
	}

}
