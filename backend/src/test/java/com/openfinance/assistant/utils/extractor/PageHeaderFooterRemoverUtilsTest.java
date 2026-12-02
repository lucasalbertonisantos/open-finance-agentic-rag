package com.openfinance.assistant.utils.extractor;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link PageHeaderFooterRemoverUtils}.
 */
class PageHeaderFooterRemoverUtilsTest {

	private static final String FOOTER_START = "Sample regulation Página ";

	private final PageHeaderFooterRemoverUtils remover = new PageHeaderFooterRemoverUtils();

	/**
	 * Checks that a page break in the middle of a sentence leaves only the sentence.
	 */
	@Test
	void removesTheHeaderAndFooterBetweenPages() {
		String text = """
				O consentimento deve
				Sample regulation Página 9 de 34
				Interno
				ter prazo determinado.""";

		assertThat(remover.remove(text, Set.of("Interno"), FOOTER_START))
			.isEqualTo("O consentimento deve\nter prazo determinado.");
	}

	/**
	 * Checks that the header is only removed when it is the whole line, even with spaces at
	 * the ends.
	 */
	@Test
	void removesOnlyLinesThatAreExactlyTheHeader() {
		String text = """
				  Interno
				Os controles internos devem ser revistos.
				Interno e externo""";

		assertThat(remover.remove(text, Set.of("Interno"), FOOTER_START))
			.isEqualTo("Os controles internos devem ser revistos.\nInterno e externo");
	}

	/**
	 * Checks that mentioning a page in the text does not remove the line.
	 */
	@Test
	void keepsLinesThatOnlyMentionAPage() {
		String text = "Conforme a Página 3 do manual, o prazo é de 12 meses.";

		assertThat(remover.remove(text, Set.of(), FOOTER_START)).isEqualTo(text);
	}

	/**
	 * Checks that a document without header only loses its footers.
	 */
	@Test
	void worksWithoutHeader() {
		String text = """
				Art. 1º Texto.
				Sample regulation Página 2 de 9
				Interno""";

		assertThat(remover.remove(text, Set.of(), FOOTER_START)).isEqualTo("Art. 1º Texto.\nInterno");
	}

}
