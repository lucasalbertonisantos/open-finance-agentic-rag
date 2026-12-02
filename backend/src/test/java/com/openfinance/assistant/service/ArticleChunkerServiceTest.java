package com.openfinance.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Collectors;

import com.openfinance.assistant.model.Chunk;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Unit tests for {@link ArticleChunkerService}.
 */
class ArticleChunkerServiceTest {

	private static final String DOCUMENT = "Sample regulation";

	private final ArticleChunkerService chunker = new ArticleChunkerService();

	/**
	 * Checks that each article becomes its own chunk.
	 */
	@Test
	void createsOneChunkPerArticle() {
		var chunks = chunker.chunk(DOCUMENT, """
				Art. 1º O cliente deve dar consentimento.
				Art. 2º O cliente pode revogar o consentimento.
				""");

		assertThat(chunks).containsExactly(
				new Chunk(DOCUMENT, "Art. 1º", "O cliente deve dar consentimento."),
				new Chunk(DOCUMENT, "Art. 2º", "O cliente pode revogar o consentimento."));
	}

	/**
	 * Checks that a paragraph stays in the chunk of its article.
	 */
	@Test
	void keepsParagraphsWithTheirArticle() {
		var chunks = chunker.chunk(DOCUMENT, """
				Art. 1º O cliente pode revogar o consentimento.
				Parágrafo único. A revogação pode ocorrer a qualquer momento.
				""");

		assertThat(chunks).containsExactly(new Chunk(DOCUMENT, "Art. 1º",
				"O cliente pode revogar o consentimento.\nParágrafo único. A revogação pode ocorrer a qualquer momento."));
	}

	/**
	 * Checks that text before the first article becomes the preamble.
	 */
	@Test
	void keepsTextBeforeTheFirstArticleAsPreamble() {
		var chunks = chunker.chunk(DOCUMENT, """
				Dispõe sobre o compartilhamento de dados.
				Art. 1º O cliente deve dar consentimento.
				""");

		assertThat(chunks).containsExactly(
				new Chunk(DOCUMENT, "Preamble", "Dispõe sobre o compartilhamento de dados."),
				new Chunk(DOCUMENT, "Art. 1º", "O cliente deve dar consentimento."));
	}

	/**
	 * Checks that mentioning an article inside a sentence does not start a chunk.
	 */
	@Test
	void doesNotSplitWhenAnotherArticleIsMentioned() {
		var chunks = chunker.chunk(DOCUMENT, "Art. 1º O prazo segue o disposto no Art. 5º desta norma, conforme o art. 6º.");

		assertThat(chunks).containsExactly(new Chunk(DOCUMENT, "Art. 1º",
				"O prazo segue o disposto no Art. 5º desta norma, conforme o art. 6º."));
	}

	/**
	 * Checks that a line starting with {@code Art. } but without a number, such as a sole
	 * article, does not start a chunk.
	 */
	@Test
	void doesNotSplitWhenArtIsNotFollowedByANumber() {
		var chunks = chunker.chunk(DOCUMENT, """
				Art. 1º O cliente deve dar consentimento.
				Art. único dos anexos.
				""");

		assertThat(chunks).containsExactly(
				new Chunk(DOCUMENT, "Art. 1º", "O cliente deve dar consentimento.\nArt. único dos anexos."));
	}

	/**
	 * Checks that an article whose text starts on the next line keeps that text.
	 */
	@Test
	void keepsTheTextOfAnArticleThatStartsOnTheNextLine() {
		var chunks = chunker.chunk(DOCUMENT, """
				Art. 10
				O cliente deve dar consentimento.
				""");

		assertThat(chunks).containsExactly(new Chunk(DOCUMENT, "Art. 10", "O cliente deve dar consentimento."));
	}

	/**
	 * Checks that blank text produces no chunks.
	 *
	 * @param text blank text to split
	 */
	@ParameterizedTest
	@ValueSource(strings = { "", "   ", "\n\n" })
	void returnsNoChunksForBlankText(String text) {
		assertThat(chunker.chunk(DOCUMENT, text)).isEmpty();
	}

	/**
	 * Checks that the number formats used in regulations are recognized.
	 *
	 * @param article article label expected in the chunk
	 */
	@ParameterizedTest
	@ValueSource(strings = { "Art. 9º", "Art. 10", "Art. 1.000", "Art. 5º-A" })
	void recognizesArticleNumberFormats(String article) {
		String separator = article.contains("º") ? " " : ". ";

		var chunks = chunker.chunk(DOCUMENT, article + separator + "Texto do artigo.");

		assertThat(chunks).containsExactly(new Chunk(DOCUMENT, article, "Texto do artigo."));
	}

	/**
	 * Checks that a real regulation produces the preamble and one chunk per article, in order.
	 */
	@Test
	void findsEveryArticleOfARealRegulation() {
		var chunks = chunker.chunk(DOCUMENT, SampleDocument.JOINT_RESOLUTION_1.text());

		assertThat(chunks).first().extracting(Chunk::section).isEqualTo("Preamble");
		assertThat(chunks).extracting(Chunk::section)
			.filteredOn(section -> !section.equals("Preamble"))
			.containsExactlyElementsOf(SampleDocument.JOINT_RESOLUTION_1.articles());
	}

	/**
	 * Checks that the chunks of a real regulation, joined again, contain the whole text in
	 * order. Dots are ignored because the one after the article number is removed.
	 */
	@Test
	void losesNoTextOfARealRegulation() {
		var chunks = chunker.chunk(DOCUMENT, SampleDocument.JOINT_RESOLUTION_1.text());

		String joined = chunks.stream()
			.map(chunk -> chunk.section().equals("Preamble") ? chunk.text() : chunk.section() + chunk.text())
			.collect(Collectors.joining());
		assertThat(withoutSpacesAndDots(joined)).isEqualTo(withoutSpacesAndDots(SampleDocument.JOINT_RESOLUTION_1.text()));
	}

	/**
	 * Removes spaces, line breaks and dots from a text.
	 *
	 * @param text text to clean
	 * @return the text without spaces and dots
	 */
	private String withoutSpacesAndDots(String text) {
		return text.codePoints()
			.filter(character -> !Character.isWhitespace(character) && character != '.')
			.collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
			.toString();
	}

}
