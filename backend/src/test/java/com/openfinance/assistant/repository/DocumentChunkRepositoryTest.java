package com.openfinance.assistant.repository;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Unit tests for the parts of {@link DocumentChunkRepository} that do not need a database.
 */
class DocumentChunkRepositoryTest {

	/**
	 * Checks that an embedding is written in the text format of pgvector, with dots as
	 * decimal separators whatever the language of the computer.
	 */
	@Test
	void writesAnEmbeddingAsPgvectorText() {
		String text = DocumentChunkRepository.toVectorText(new float[] { 0.5f, -1.25f, 0f });

		assertThat(text).isEqualTo("[0.5,-1.25,0.0]");
	}

}
