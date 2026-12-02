package com.openfinance.assistant.utils.extractor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.openfinance.assistant.service.SampleDocument;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Unit tests for {@link PdfTextExtractorUtils}, with the PDFs of real regulations.
 */
class PdfTextExtractorUtilsTest {

	private static final String PAGE_LABEL = "Interno";

	private static final String PAGE_FOOTER = "Resolução Conjunta nº 1, de 4 de maio de 2020";

	private final PdfTextExtractorUtils extractor = new PdfTextExtractorUtils();

	/**
	 * Lists the regulations used by the parameterized tests.
	 *
	 * @return the sample regulations
	 */
	static Stream<SampleDocument> samples() {
		return Stream.of(SampleDocument.JOINT_RESOLUTION_1, SampleDocument.CIRCULAR_4015);
	}

	/**
	 * Checks that all articles are extracted once, in order, each at the start of a line.
	 *
	 * @param sample regulation to extract
	 */
	@ParameterizedTest
	@MethodSource("samples")
	void extractsEveryArticleAtTheStartOfALine(SampleDocument sample) {
		String text = extractor.extract(sample.pdf());

		assertThat(articleLabels(text)).containsExactlyElementsOf(sample.articles());
	}

	/**
	 * Checks that every character is extracted, by counting them in the reference text.
	 *
	 * @param sample regulation to extract
	 */
	@ParameterizedTest
	@MethodSource("samples")
	void losesNoCharacter(SampleDocument sample) {
		String text = extractor.extract(sample.pdf());

		assertThat(characterCounts(text)).isEqualTo(characterCounts(sample.text()));
	}

	/**
	 * Checks that the text keeps the reading order of the reference text, ignoring page
	 * labels and footers.
	 */
	@Test
	void keepsTheReadingOrder() {
		String text = extractor.extract(SampleDocument.JOINT_RESOLUTION_1.pdf());

		assertThat(bodyWithoutSpaces(text)).isEqualTo(bodyWithoutSpaces(SampleDocument.JOINT_RESOLUTION_1.text()));
	}

	/**
	 * Checks that content that is not a PDF is rejected.
	 */
	@Test
	void rejectsContentThatIsNotAPdf() {
		byte[] content = "not a PDF".getBytes();

		assertThatThrownBy(() -> extractor.extract(content)).isInstanceOf(UncheckedIOException.class);
	}

	/**
	 * Lists the labels of the lines that start an article.
	 *
	 * @param text text of the document
	 * @return the labels, without the dot after the number
	 */
	private List<String> articleLabels(String text) {
		return text.lines()
			.map(String::strip)
			.filter(line -> line.startsWith("Art. ") && Character.isDigit(line.charAt(5)))
			.map(line -> "Art. " + line.split(" ")[1].replace(".", ""))
			.toList();
	}

	/**
	 * Counts each character of a text, except spaces and line breaks.
	 *
	 * @param text text to count
	 * @return the number of occurrences of each character
	 */
	private Map<Integer, Long> characterCounts(String text) {
		return withoutSpaces(text).chars()
			.boxed()
			.collect(Collectors.groupingBy(character -> character, TreeMap::new, Collectors.counting()));
	}

	/**
	 * Removes page labels, page footers, spaces and line breaks from a text.
	 *
	 * @param text text of the document
	 * @return the body of the document, without spaces
	 */
	private String bodyWithoutSpaces(String text) {
		return withoutSpaces(text.lines()
			.map(String::strip)
			.filter(line -> !line.equals(PAGE_LABEL) && !line.startsWith(PAGE_FOOTER))
			.collect(Collectors.joining()));
	}

	/**
	 * Removes spaces and line breaks from a text.
	 *
	 * @param text text to clean
	 * @return the text without spaces
	 */
	private String withoutSpaces(String text) {
		return text.codePoints()
			.filter(character -> !Character.isWhitespace(character))
			.collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
			.toString();
	}

}
