package com.openfinance.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import com.openfinance.assistant.utils.extractor.BcbHtmlTextExtractorUtils;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link RevokedWordingRemoverService}.
 */
class RevokedWordingRemoverServiceTest {

	private final RevokedWordingRemoverService remover = new RevokedWordingRemoverService();

	private final BcbHtmlTextExtractorUtils extractor = new BcbHtmlTextExtractorUtils();

	/**
	 * Checks that the three kinds of struck-through text are removed.
	 */
	@Test
	void removesStruckThroughText() {
		String html = "<p>deve <s>autorizar</s><strike>aceitar</strike><del>aprovar</del><b>consentir</b>.</p>";

		assertThat(extractor.toText(remover.remove(html))).isEqualTo("deve consentir.");
	}

	/**
	 * Checks that an HTML without revoked wording produces the same text as before, so the
	 * removal changes nothing else, not even the spaces between tags.
	 */
	@Test
	void changesNothingElse() {
		String html = extractor.htmlOf(SampleDocument.MANUAL_SECURITY.json());

		assertThat(extractor.toText(remover.remove(html))).isEqualTo(extractor.toText(html));
	}

	/**
	 * Checks that the revoked wording of the Resolução BCB nº 32/2020 is removed, leaving one
	 * version of each of its 28 articles and no mention of the former name of Open Finance.
	 */
	@Test
	void keepsOneVersionOfEachArticleOfARealRegulation() {
		String html = extractor.htmlOf(SampleDocument.BCB_RESOLUTION_32.json());

		String text = extractor.toText(remover.remove(html));

		assertThat(articleLabels(text)).containsExactlyElementsOf(SampleDocument.BCB_RESOLUTION_32.articles());
		assertThat(text).doesNotContain("Open Banking").contains("Open Finance");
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
