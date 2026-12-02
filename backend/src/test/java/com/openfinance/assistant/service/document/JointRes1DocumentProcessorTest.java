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
 * Unit tests for {@link JointRes1DocumentProcessor}, with the PDF of the regulation.
 */
class JointRes1DocumentProcessorTest {

	private static final SampleDocument SAMPLE = SampleDocument.JOINT_RESOLUTION_1;

	private static final int PAGES = 34;

	private final PdfTextExtractorUtils extractor = new PdfTextExtractorUtils();

	private final JointRes1DocumentProcessor processor = new JointRes1DocumentProcessor(extractor,
			new PageHeaderFooterRemoverUtils(), new ArticleChunkerService());

	/**
	 * Checks that the code matches the one registered in the document table.
	 */
	@Test
	void hasTheCodeRegisteredInTheDocumentTable() {
		assertThat(processor.code()).isEqualTo("RES_CONJ_1");
	}

	/**
	 * Checks that the preamble and the 69 articles become chunks, in order, with the
	 * document name used in citations.
	 */
	@Test
	void createsThePreambleAndOneChunkPerArticle() {
		List<Chunk> chunks = processor.chunk(processor.extractText(SAMPLE.pdf()));

		assertThat(chunks).extracting(Chunk::section).first().isEqualTo("Preamble");
		assertThat(chunks).extracting(Chunk::section)
			.filteredOn(section -> !section.equals("Preamble"))
			.containsExactlyElementsOf(SAMPLE.articles());
		assertThat(chunks).extracting(Chunk::document).containsOnly("Resolução Conjunta nº 1/2020");
	}

	/**
	 * Checks that no chunk keeps a page header or footer line.
	 */
	@Test
	void keepsNoPageHeaderOrFooterInTheChunks() {
		List<String> lines = processor.chunk(processor.extractText(SAMPLE.pdf()))
			.stream()
			.flatMap(chunk -> chunk.text().lines())
			.map(String::strip)
			.toList();

		assertThat(lines).doesNotContain("Interno").noneMatch(line -> line.contains("Página") && line.contains("de 34"));
	}

	/**
	 * Checks that exactly one header per page and one footer per page from page 2 on are
	 * removed, and nothing else.
	 */
	@Test
	void removesOnlyThePageHeadersAndFooters() {
		String extracted = extractor.extract(SAMPLE.pdf());

		String cleaned = processor.extractText(SAMPLE.pdf());

		List<String> footers = IntStream.rangeClosed(2, PAGES)
			.mapToObj(page -> "Resolução Conjunta nº 1, de 4 de maio de 2020 Página " + page + " de " + PAGES)
			.toList();
		int removedCharacters = PAGES * nonSpaceLength("Interno")
				+ footers.stream().mapToInt(this::nonSpaceLength).sum();
		assertThat(extracted.lines().count() - cleaned.lines().count()).isEqualTo(PAGES + footers.size());
		assertThat(nonSpaceLength(cleaned)).isEqualTo(nonSpaceLength(extracted) - removedCharacters);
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
