package com.openfinance.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Unit tests for {@link BcbHtmlTextExtractorService}. The real responses are compared with
 * reference texts extracted by another tool (the HTML parser of Python).
 */
class BcbHtmlTextExtractorServiceTest {

	private final BcbHtmlTextExtractorService extractor = new BcbHtmlTextExtractorService();

	/**
	 * Lists the regulations returned as JSON.
	 *
	 * @return the sample regulations
	 */
	static Stream<SampleDocument> samples() {
		return Stream.of(SampleDocument.BCB_RESOLUTION_32, SampleDocument.MANUAL_APIS, SampleDocument.MANUAL_SECURITY,
				SampleDocument.MANUAL_SCOPE, SampleDocument.MANUAL_CUSTOMER_EXPERIENCE);
	}

	/**
	 * Checks that struck-through text is removed, that each paragraph becomes one line and
	 * that special spaces are normalized.
	 */
	@Test
	void keepsOnlyTheCurrentWordingOneParagraphPerLine() {
		String html = "<p>Art. 1º <span>O cliente</span>\\n deve <s>autorizar</s><b>consentir</b>.</p>"
				+ "<p>Art.&nbsp;2º&#8203; Texto<br>em duas linhas</p>";

		String text = extractor.extract(jsonWith(html));

		assertThat(text).isEqualTo("Art. 1º O cliente deve consentir.\nArt. 2º Texto\nem duas linhas");
	}

	/**
	 * Checks that the revoked wording of the Resolução BCB nº 32/2020 is removed, leaving one
	 * version of each of its 28 articles.
	 */
	@Test
	void keepsOneVersionOfEachArticle() {
		String text = extractor.extract(SampleDocument.BCB_RESOLUTION_32.json());

		assertThat(articleLabels(text)).containsExactlyElementsOf(SampleDocument.BCB_RESOLUTION_32.articles());
		assertThat(text).doesNotContain("Open Banking").contains("Open Finance");
	}

	/**
	 * Checks that the extracted text matches the reference, line by line.
	 *
	 * @param sample regulation to extract
	 */
	@ParameterizedTest
	@MethodSource("samples")
	void matchesTheReference(SampleDocument sample) {
		String text = extractor.extract(sample.json());

		assertThat(text.lines()).containsExactlyElementsOf(sample.text().lines().toList());
	}

	/**
	 * Checks that content that is not JSON is rejected.
	 */
	@Test
	void rejectsContentThatIsNotJson() {
		byte[] content = "<html>not json</html>".getBytes(StandardCharsets.UTF_8);

		assertThatThrownBy(() -> extractor.extract(content)).isInstanceOf(IllegalArgumentException.class);
	}

	/**
	 * Checks that a JSON without the regulation text is rejected.
	 */
	@Test
	void rejectsJsonWithoutText() {
		byte[] content = "{\"conteudo\":[{\"Titulo\":\"x\"}]}".getBytes(StandardCharsets.UTF_8);

		assertThatThrownBy(() -> extractor.extract(content)).isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("no regulation text");
	}

	/**
	 * Builds a JSON like the one of the regulation search, with the given HTML.
	 *
	 * @param html HTML of the regulation, already escaped for JSON
	 * @return the JSON content
	 */
	private byte[] jsonWith(String html) {
		return ("{\"conteudo\":[{\"Texto\":\"" + html + "\"}]}").getBytes(StandardCharsets.UTF_8);
	}

	/**
	 * Lists the labels of the lines that start an article.
	 *
	 * @param text extracted text
	 * @return the labels, without the dot after the number
	 */
	private List<String> articleLabels(String text) {
		return text.lines()
			.filter(line -> line.startsWith("Art. ") && Character.isDigit(line.charAt(5)))
			.map(line -> "Art. " + line.split(" ")[1].replace(".", ""))
			.toList();
	}

}
