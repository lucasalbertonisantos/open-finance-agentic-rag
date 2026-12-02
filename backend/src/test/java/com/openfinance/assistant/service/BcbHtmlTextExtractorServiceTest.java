package com.openfinance.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link BcbHtmlTextExtractorService}. The real responses are compared with
 * reference texts extracted by another tool (the HTML parser of Python).
 */
class BcbHtmlTextExtractorServiceTest {

	private static final String BCB_RESOLUTION_32 = "/documents/resolucao-bcb-32-2020";

	private static final String SECURITY_MANUAL = "/documents/manual-seguranca-in-720-2026";

	/** Current articles of the Resolução BCB nº 32/2020, from its list of amendments. */
	private static final List<String> BCB_RESOLUTION_32_ARTICLES = List.of("Art. 1º", "Art. 2º", "Art. 3º",
			"Art. 4º", "Art. 5º", "Art. 6º", "Art. 6º-A", "Art. 7º", "Art. 8º", "Art. 9º", "Art. 10", "Art. 10-A",
			"Art. 11", "Art. 12", "Art. 13", "Art. 14", "Art. 15", "Art. 15-A", "Art. 15-B", "Art. 16", "Art. 16-A",
			"Art. 16-B", "Art. 16-C", "Art. 16-D", "Art. 16-E", "Art. 17", "Art. 17-A", "Art. 18");

	private final BcbHtmlTextExtractorService extractor = new BcbHtmlTextExtractorService();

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
		String text = extractor.extract(read(BCB_RESOLUTION_32 + ".json"));

		assertThat(articleLabels(text)).containsExactlyElementsOf(BCB_RESOLUTION_32_ARTICLES);
		assertThat(text).doesNotContain("Open Banking").contains("Open Finance");
	}

	/**
	 * Checks that the text of the Resolução BCB nº 32/2020 matches the reference, line by
	 * line.
	 */
	@Test
	void matchesTheReferenceForTheBcbResolution32() {
		String text = extractor.extract(read(BCB_RESOLUTION_32 + ".json"));

		assertThat(text.lines()).containsExactlyElementsOf(referenceLines(BCB_RESOLUTION_32));
	}

	/**
	 * Checks that the text of the Security Manual matches the reference, line by line.
	 */
	@Test
	void matchesTheReferenceForTheSecurityManual() {
		String text = extractor.extract(read(SECURITY_MANUAL + ".json"));

		assertThat(text.lines()).containsExactlyElementsOf(referenceLines(SECURITY_MANUAL));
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

	/**
	 * Reads the lines of a reference text.
	 *
	 * @param path path of the files, without the extension
	 * @return the lines of the reference text
	 */
	private List<String> referenceLines(String path) {
		return new String(read(path + ".txt"), StandardCharsets.UTF_8).lines().toList();
	}

	/**
	 * Reads a test file.
	 *
	 * @param path path of the file
	 * @return the content of the file
	 */
	private byte[] read(String path) {
		try (InputStream file = getClass().getResourceAsStream(path)) {
			return file.readAllBytes();
		}
		catch (IOException ex) {
			throw new IllegalStateException(ex);
		}
	}

}
