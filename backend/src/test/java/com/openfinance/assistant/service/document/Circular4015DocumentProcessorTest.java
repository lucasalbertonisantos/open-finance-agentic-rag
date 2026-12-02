package com.openfinance.assistant.service.document;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.IntStream;

import com.openfinance.assistant.model.Chunk;
import com.openfinance.assistant.service.ArticleChunkerService;
import com.openfinance.assistant.service.SampleDocument;
import com.openfinance.assistant.utils.extractor.PageHeaderFooterRemoverUtils;
import com.openfinance.assistant.utils.extractor.PdfTextExtractorUtils;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link Circular4015DocumentProcessor}, with the PDF of the regulation.
 */
class Circular4015DocumentProcessorTest {

	private static final SampleDocument SAMPLE = SampleDocument.CIRCULAR_4015;

	private static final int PAGES = 9;

	private final PdfTextExtractorUtils extractor = new PdfTextExtractorUtils();

	private final Circular4015DocumentProcessor processor = new Circular4015DocumentProcessor(extractor,
			new PageHeaderFooterRemoverUtils(), new ArticleChunkerService());

	/**
	 * Checks that the code matches the one registered in the document table.
	 */
	@Test
	void hasTheCodeRegisteredInTheDocumentTable() {
		assertThat(processor.code()).isEqualTo("CIRC_4015");
	}

	/**
	 * Checks that the preamble and the 8 articles become chunks, in order, with the document
	 * name used in citations.
	 */
	@Test
	void createsThePreambleAndOneChunkPerArticle() {
		List<Chunk> chunks = processor.chunk(processor.extractText(SAMPLE.pdf()));

		assertThat(chunks).extracting(Chunk::section).first().isEqualTo("Preamble");
		assertThat(chunks).extracting(Chunk::section)
			.filteredOn(section -> !section.equals("Preamble"))
			.containsExactlyElementsOf(SAMPLE.articles());
		assertThat(chunks).extracting(Chunk::document).containsOnly("Circular nº 4.015/2020");
	}

	/**
	 * Checks that exactly one footer per page from page 2 on is removed, and nothing else.
	 */
	@Test
	void removesOnlyThePageFooters() {
		String extracted = extractor.extract(SAMPLE.pdf());

		String cleaned = processor.extractText(SAMPLE.pdf());

		List<String> footers = IntStream.rangeClosed(2, PAGES)
			.mapToObj(page -> "Circular nº 4.015, de 4 de maio de 2020 Página " + page + " de " + PAGES)
			.toList();
		assertThat(extracted.lines().count() - cleaned.lines().count()).isEqualTo(footers.size());
		assertThat(nonSpaceLength(cleaned))
			.isEqualTo(nonSpaceLength(extracted) - footers.stream().mapToInt(this::nonSpaceLength).sum());
	}

	/**
	 * Counts the characters of a text, except spaces and line breaks.
	 *
	 * @param text text to count
	 * @return the number of characters
	 */
	private int nonSpaceLength(String text) {
		return (int) text.codePoints().filter(character -> !Character.isWhitespace(character)).count();
	}

}
