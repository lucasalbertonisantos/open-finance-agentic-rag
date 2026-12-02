package com.openfinance.assistant.utils.extractor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;

import com.openfinance.assistant.service.SampleDocument;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link BcbHtmlTextExtractorUtils}. The removal of revoked wording is a
 * business rule, tested in the service that applies it.
 */
class BcbHtmlTextExtractorUtilsTest {

	private final BcbHtmlTextExtractorUtils extractor = new BcbHtmlTextExtractorUtils();

	/**
	 * Checks that the HTML is read from the JSON of the regulation search.
	 */
	@Test
	void readsTheHtmlFromTheJson() {
		byte[] content = "{\"conteudo\":[{\"Texto\":\"<p>Art. 1º Texto.</p>\"}]}".getBytes(StandardCharsets.UTF_8);

		assertThat(extractor.htmlOf(content)).isEqualTo("<p>Art. 1º Texto.</p>");
	}

	/**
	 * Checks that a real response has the HTML of the regulation.
	 */
	@Test
	void readsTheHtmlOfARealResponse() {
		assertThat(extractor.htmlOf(SampleDocument.MANUAL_SECURITY.json())).contains("<p").contains("Open Finance");
	}

	/**
	 * Checks that each paragraph becomes one line and that special spaces are normalized.
	 */
	@Test
	void convertsEachParagraphIntoOneLine() {
		String html = "<p>Art. 1º <span>O cliente</span>\n deve <b>consentir</b>.</p>"
				+ "<p>Art.&nbsp;2º&#8203; Texto<br>em duas linhas</p>";

		assertThat(extractor.toText(html))
			.isEqualTo("Art. 1º O cliente deve consentir.\nArt. 2º Texto\nem duas linhas");
	}

	/**
	 * Checks that the page title, styles and scripts are not part of the text.
	 */
	@Test
	void removesTextThatIsNotContent() {
		String html = "<title>Resolução Nº 32</title><style>p {color: red;}</style><p>Art. 1º Texto.</p>"
				+ "<script>var x = 1;</script>";

		assertThat(extractor.toText(html)).isEqualTo("Art. 1º Texto.");
	}

	/**
	 * Checks that struck-through text is kept, because removing revoked wording is not a
	 * concern of this class.
	 */
	@Test
	void keepsStruckThroughText() {
		assertThat(extractor.toText("<p>deve <s>autorizar</s> consentir</p>")).isEqualTo("deve autorizar consentir");
	}

	/**
	 * Checks that content that is not JSON is rejected.
	 */
	@Test
	void rejectsContentThatIsNotJson() {
		byte[] content = "<html>not json</html>".getBytes(StandardCharsets.UTF_8);

		assertThatThrownBy(() -> extractor.htmlOf(content)).isInstanceOf(IllegalArgumentException.class);
	}

	/**
	 * Checks that a JSON without the regulation text is rejected.
	 */
	@Test
	void rejectsJsonWithoutText() {
		byte[] content = "{\"conteudo\":[{\"Titulo\":\"x\"}]}".getBytes(StandardCharsets.UTF_8);

		assertThatThrownBy(() -> extractor.htmlOf(content)).isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("no regulation text");
	}

}
