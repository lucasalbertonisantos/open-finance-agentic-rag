package com.openfinance.assistant.service.document;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.Collectors;

import com.openfinance.assistant.model.Chunk;
import com.openfinance.assistant.service.ArticleChunkerService;
import com.openfinance.assistant.service.RevokedWordingRemoverService;
import com.openfinance.assistant.service.SampleDocument;
import com.openfinance.assistant.utils.extractor.BcbHtmlTextExtractorUtils;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link BcbRes32DocumentProcessor}, with the real JSON of the regulation.
 */
class BcbRes32DocumentProcessorTest {

	private static final SampleDocument SAMPLE = SampleDocument.BCB_RESOLUTION_32;

	private final BcbRes32DocumentProcessor processor = new BcbRes32DocumentProcessor(
			new BcbHtmlTextExtractorUtils(), new RevokedWordingRemoverService(), new ArticleChunkerService());

	/**
	 * Checks that the code matches the one registered in the document table.
	 */
	@Test
	void hasTheCodeRegisteredInTheDocumentTable() {
		assertThat(processor.code()).isEqualTo("RES_BCB_32");
	}

	/**
	 * Checks that the extracted text matches the reference extracted by another tool (the
	 * HTML parser of Python, without struck-through text), line by line.
	 */
	@Test
	void extractsTheTextOfTheReference() {
		String text = processor.extractText(SAMPLE.json());

		assertThat(text.lines()).containsExactlyElementsOf(SAMPLE.text().lines().toList());
	}

	/**
	 * Checks that the preamble and the 28 current articles become chunks, in order, with the
	 * document name used in citations.
	 */
	@Test
	void createsThePreambleAndOneChunkPerArticle() {
		List<Chunk> chunks = processor.chunk(processor.extractText(SAMPLE.json()));

		assertThat(chunks).extracting(Chunk::section).first().isEqualTo("Preamble");
		assertThat(chunks).extracting(Chunk::section)
			.filteredOn(section -> !section.equals("Preamble"))
			.containsExactlyElementsOf(SAMPLE.articles());
		assertThat(chunks).extracting(Chunk::document).containsOnly("Resolução BCB nº 32/2020");
	}

	/**
	 * Checks that no chunk keeps the revoked wording, which used the former name of Open
	 * Finance.
	 */
	@Test
	void keepsNoRevokedWording() {
		List<Chunk> chunks = processor.chunk(processor.extractText(SAMPLE.json()));

		assertThat(chunks).extracting(Chunk::text).noneMatch(text -> text.contains("Open Banking"));
	}

	/**
	 * Checks that the chunks, joined again, contain the whole text in order. Dots are ignored
	 * because the one after the article number is removed.
	 */
	@Test
	void losesNoText() {
		String text = processor.extractText(SAMPLE.json());

		String joined = processor.chunk(text)
			.stream()
			.map(chunk -> chunk.section().equals("Preamble") ? chunk.text() : chunk.section() + chunk.text())
			.collect(Collectors.joining());
		assertThat(withoutSpacesAndDots(joined)).isEqualTo(withoutSpacesAndDots(text));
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
