package com.openfinance.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import com.openfinance.assistant.model.Chunk;
import com.openfinance.assistant.utils.TokenCounterUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link ChunkSplitterService}. The token counter is replaced by one that
 * counts words, so the rules can be checked with small numbers. It ignores the first line of
 * the embedded text, the context line, so the numbers refer only to the text of the chunk;
 * the limit with the context line is checked with the real tokenizer in
 * {@code ChunkSplitterServiceDocumentsTest}.
 */
class ChunkSplitterServiceTest {

	private static final String DOCUMENT = "Sample document";

	private static final int MAX_TOKENS = 10;

	private final TokenCounterUtils counter = mock(TokenCounterUtils.class);

	private final ChunkSplitterService splitter = new ChunkSplitterService(counter, MAX_TOKENS);

	/**
	 * Makes the counter return the number of words of the text after its context line.
	 */
	@BeforeEach
	void countWords() {
		when(counter.count(anyString()))
			.thenAnswer(invocation -> wordCount(afterFirstLine(invocation.getArgument(0))));
	}

	/**
	 * Checks that a chunk within the limit is kept as it is.
	 */
	@Test
	void keepsAChunkThatFits() {
		Chunk chunk = new Chunk(DOCUMENT, "Art. 1º", "a b c");

		assertThat(splitter.split(chunk)).containsExactly(chunk);
	}

	/**
	 * Checks that a long chunk is split between lines, with its first line repeated at the
	 * start of each part and each part labeled.
	 */
	@Test
	void splitsBetweenLinesAndRepeatsTheFirstLine() {
		Chunk chunk = new Chunk(DOCUMENT, "3.1", "Título\na1 a2 a3 a4\nb1 b2 b3 b4\nc1 c2 c3 c4");

		assertThat(splitter.split(chunk)).containsExactly(
				new Chunk(DOCUMENT, "3.1 (part 1 of 2)", "Título\na1 a2 a3 a4\nb1 b2 b3 b4"),
				new Chunk(DOCUMENT, "3.1 (part 2 of 2)", "Título\nc1 c2 c3 c4"));
	}

	/**
	 * Checks that a line that is too long is split between sentences.
	 */
	@Test
	void splitsALongLineBetweenSentences() {
		Chunk chunk = new Chunk(DOCUMENT, "Art. 2º", "H\ns1 s2 s3 s4 s5. t1 t2 t3 t4 t5. u1 u2.");

		assertThat(splitter.split(chunk)).containsExactly(
				new Chunk(DOCUMENT, "Art. 2º (part 1 of 2)", "H\ns1 s2 s3 s4 s5."),
				new Chunk(DOCUMENT, "Art. 2º (part 2 of 2)", "H\nt1 t2 t3 t4 t5. u1 u2."));
	}

	/**
	 * Checks that a sentence that is too long is split between words.
	 */
	@Test
	void splitsALongSentenceBetweenWords() {
		Chunk chunk = new Chunk(DOCUMENT, "Art. 3º", "H\nw1 w2 w3 w4 w5 w6 w7 w8 w9 w10 w11 w12 w13 w14");

		assertThat(splitter.split(chunk)).containsExactly(
				new Chunk(DOCUMENT, "Art. 3º (part 1 of 2)", "H\nw1 w2 w3 w4 w5 w6 w7 w8 w9"),
				new Chunk(DOCUMENT, "Art. 3º (part 2 of 2)", "H\nw10 w11 w12 w13 w14"));
	}

	/**
	 * Checks that a first line longer than half of the limit is not repeated, so the parts
	 * keep room for their own text.
	 */
	@Test
	void doesNotRepeatALongFirstLine() {
		Chunk chunk = new Chunk(DOCUMENT, "Art. 4º", "h1 h2 h3 h4 h5 h6\na1 a2 a3 a4 a5 a6");

		assertThat(splitter.split(chunk)).containsExactly(
				new Chunk(DOCUMENT, "Art. 4º (part 1 of 2)", "h1 h2 h3 h4 h5 h6"),
				new Chunk(DOCUMENT, "Art. 4º (part 2 of 2)", "a1 a2 a3 a4 a5 a6"));
	}

	/**
	 * Checks that a list keeps its order, with long chunks replaced by their parts.
	 */
	@Test
	void splitsTheLongChunksOfAList() {
		Chunk small = new Chunk(DOCUMENT, "Art. 1º", "a b c");
		Chunk large = new Chunk(DOCUMENT, "Art. 2º", "Título\na1 a2 a3 a4\nb1 b2 b3 b4\nc1 c2 c3 c4");

		List<Chunk> chunks = splitter.split(List.of(small, large, small));

		assertThat(chunks).extracting(Chunk::section)
			.containsExactly("Art. 1º", "Art. 2º (part 1 of 2)", "Art. 2º (part 2 of 2)", "Art. 1º");
	}

	/**
	 * Removes the first line of a text, which is the context line of the embedded text.
	 *
	 * @param text embedded text
	 * @return the text after the first line
	 */
	private static String afterFirstLine(String text) {
		int lineBreak = text.indexOf('\n');
		return lineBreak < 0 ? "" : text.substring(lineBreak + 1);
	}

	/**
	 * Counts the words of a text, separated by spaces or line breaks.
	 *
	 * @param text text to count
	 * @return the number of words
	 */
	private static int wordCount(String text) {
		int words = 0;
		boolean inWord = false;
		for (int i = 0; i < text.length(); i++) {
			boolean letter = !Character.isWhitespace(text.charAt(i));
			if (letter && !inWord) {
				words++;
			}
			inWord = letter;
		}
		return words;
	}

}
