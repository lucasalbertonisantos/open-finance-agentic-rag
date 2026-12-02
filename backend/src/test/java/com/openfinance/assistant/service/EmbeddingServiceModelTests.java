package com.openfinance.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.nio.file.Path;
import java.time.Duration;

import com.openfinance.assistant.service.EmbeddingService.EmbeddingSettings;
import com.openfinance.assistant.utils.ModelFileUtils;
import com.openfinance.assistant.utils.TokenCounterUtils;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Tests of {@link EmbeddingService} with the real model. The model file has about 450 MB, so
 * these tests run with the integration tests, in the CI, where the file is cached between
 * runs.
 */
@Tag("integration")
class EmbeddingServiceModelTests {

	private static final TokenCounterUtils TOKENIZER = new TokenCounterUtils(
			"models/multilingual-e5-small/tokenizer.json",
			"0b44a9d7b51c3c62626640cda0e2c2f70fdacdc25bbbd68038369d14ebdf4c39", "passage:");

	/** Same values as {@code application.properties}. */
	private static final EmbeddingSettings SETTINGS = new EmbeddingSettings(
			"https://huggingface.co/intfloat/multilingual-e5-small/resolve/614241f622f53c4eeff9890bdc4f31cfecc418b3/onnx/model.onnx",
			"ca456c06b3a9505ddfd9131408916dd79290368331e7d76bb621f1cba6bc8665",
			Path.of(System.getProperty("user.home"), ".cache", "open-finance-agentic-rag", "models"),
			Duration.ofMinutes(15), "passage:", "query:", 512);

	private static final EmbeddingService SERVICE = new EmbeddingService(TOKENIZER, new ModelFileUtils(), SETTINGS);

	private static final String REVOKE = "O cliente pode revogar o consentimento a qualquer momento.";

	private static final String BALANCE = "A API retorna o saldo disponível da conta do cliente.";

	/**
	 * Releases the model and the tokenizer after the tests.
	 */
	@AfterAll
	static void close() {
		SERVICE.close();
		TOKENIZER.close();
	}

	/**
	 * Checks that an embedding has 384 values and length 1.
	 */
	@Test
	void returnsANormalizedVectorOf384Values() {
		float[] embedding = SERVICE.embedPassage(REVOKE);

		assertThat(embedding).hasSize(384);
		assertThat(length(embedding)).isCloseTo(1.0, within(1e-4));
	}

	/**
	 * Checks that a question is closer to the passage with the same meaning, even with other
	 * words.
	 */
	@Test
	void placesTextsWithTheSameMeaningCloser() {
		float[] question = SERVICE.embedQuery("Como cancelar o consentimento?");

		assertThat(similarity(question, SERVICE.embedPassage(REVOKE)))
			.isGreaterThan(similarity(question, SERVICE.embedPassage(BALANCE)));
	}

	/**
	 * Checks that a question in English finds the passage in Portuguese with the same
	 * meaning.
	 */
	@Test
	void matchesMeaningsAcrossLanguages() {
		float[] question = SERVICE.embedQuery("Can the customer revoke consent?");

		assertThat(similarity(question, SERVICE.embedPassage(REVOKE)))
			.isGreaterThan(similarity(question, SERVICE.embedPassage(BALANCE)));
	}

	/**
	 * Calculates the cosine similarity of two normalized vectors.
	 *
	 * @param first first vector
	 * @param second second vector
	 * @return the similarity, from -1 to 1
	 */
	private static double similarity(float[] first, float[] second) {
		double dot = 0;
		for (int i = 0; i < first.length; i++) {
			dot += first[i] * second[i];
		}
		return dot;
	}

	/**
	 * Calculates the length of a vector.
	 *
	 * @param vector vector to measure
	 * @return the length
	 */
	private static double length(float[] vector) {
		return Math.sqrt(similarity(vector, vector));
	}

}
