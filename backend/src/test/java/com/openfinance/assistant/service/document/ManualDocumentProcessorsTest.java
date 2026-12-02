package com.openfinance.assistant.service.document;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import com.openfinance.assistant.model.Chunk;
import com.openfinance.assistant.service.BcbManualChunkerService;
import com.openfinance.assistant.service.RevokedWordingRemoverService;
import com.openfinance.assistant.service.SampleDocument;
import com.openfinance.assistant.utils.extractor.BcbHtmlTextExtractorUtils;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Unit tests for the four manual processors, with the real JSON of each manual. The expected
 * sections and items were found with another implementation (a Python prototype).
 */
class ManualDocumentProcessorsTest {

	private static final BcbHtmlTextExtractorUtils EXTRACTOR = new BcbHtmlTextExtractorUtils();

	private static final RevokedWordingRemoverService REMOVER = new RevokedWordingRemoverService();

	private static final BcbManualChunkerService CHUNKER = new BcbManualChunkerService();

	/**
	 * Lists each processor with its manual, code, name and expected chunk labels.
	 *
	 * @return the arguments of the parameterized tests
	 */
	static Stream<Arguments> manuals() {
		return Stream.of(
				Arguments.of(new ManualApisDocumentProcessor(EXTRACTOR, REMOVER, CHUNKER), SampleDocument.MANUAL_APIS,
						"MANUAL_APIS", "Manual de APIs do Open Finance (IN BCB nº 615/2025)",
						labels("1", "2", "3", "3.1", "3.2", "3.3", "3.4", "3.5", "3.6", "3.7", "3.8", "4", "4.1", "4.2",
								"4.3", "4.4", "4.5", "4.6", "4.7", "4.8", "4.9", "5", "5.1", "5.1.1", "5.1.2", "5.2", "5.3",
								"5.3.1", "5.3.2", "5.3.3", "5.4", "5.4.1", "5.4.2", "5.5", "6")),
				Arguments.of(new ManualSecurityDocumentProcessor(EXTRACTOR, REMOVER, CHUNKER), SampleDocument.MANUAL_SECURITY,
						"MANUAL_SECURITY", "Manual de Segurança do Open Finance (IN BCB nº 720/2026)",
						labels(securityManualItems())),
				Arguments.of(new ManualScopeDocumentProcessor(EXTRACTOR, REMOVER, CHUNKER), SampleDocument.MANUAL_SCOPE,
						"MANUAL_SCOPE",
						"Manual de Escopo de Dados e Serviços do Open Finance (IN BCB nº 759/2026)",
						labels("1", "2", "2.1", "2.2", "2.3", "2.4", "2.4.1", "2.4.2", "2.5", "2.5.1", "2.5.2", "2.5.3",
								"3.1", "3.2", "3.3", "3.3.1", "3.3.2", "3.3.3", "3.3.4", "3.4", "3.4.1", "3.4.2", "3.5",
								"3.6", "3.6.1", "3.6.1.1", "3.6.1.2", "3.6.2", "3.7", "4.1", "4.2", "5.1", "5.2", "5.3",
								"5.4", "5.4.1", "5.4.2", "5.4.3", "5.4.4", "5.4.5", "5.5", "6", "6.1", "6.1.1", "6.1.2",
								"6.1.3", "6.2", "7", "8", "8.1")),
				Arguments.of(new ManualCustomerExperienceDocumentProcessor(EXTRACTOR, REMOVER, CHUNKER),
						SampleDocument.MANUAL_CUSTOMER_EXPERIENCE, "MANUAL_CX",
						"Manual de Experiência do Cliente no Open Finance (IN BCB nº 760/2026)",
						labels("1", "2", "3", "3.1", "3.2", "3.3", "3.4", "4", "4.1", "4.1.1", "4.1.2", "4.1.3",
								"4.1.3.1", "4.1.3.2", "4.1.4", "4.1.4.1", "4.1.4.2", "4.1.4.3", "4.1.4.4", "4.1.5", "4.1.6",
								"4.1.7", "4.1.8", "4.1.9", "4.2", "5")));
	}

	/**
	 * Checks that the code and the document name match the document table.
	 *
	 * @param processor processor of the manual
	 * @param sample real manual
	 * @param code expected code
	 * @param name expected document name
	 * @param labels expected chunk labels
	 */
	@ParameterizedTest(name = "{2}")
	@MethodSource("manuals")
	void matchesTheDocumentTable(BcbManualDocumentProcessor processor, SampleDocument sample, String code,
			String name, List<String> labels) {
		List<Chunk> chunks = processor.chunk(processor.extractText(sample.json()));

		assertThat(processor.code()).isEqualTo(code);
		assertThat(chunks).extracting(Chunk::document).containsOnly(name);
	}

	/**
	 * Checks that the extracted text matches the reference extracted by another tool (the
	 * HTML parser of Python), line by line.
	 *
	 * @param processor processor of the manual
	 * @param sample real manual
	 * @param code expected code
	 * @param name expected document name
	 * @param labels expected chunk labels
	 */
	@ParameterizedTest(name = "{2}")
	@MethodSource("manuals")
	void extractsTheTextOfTheReference(BcbManualDocumentProcessor processor, SampleDocument sample, String code,
			String name, List<String> labels) {
		String text = processor.extractText(sample.json());

		assertThat(text.lines()).containsExactlyElementsOf(sample.text().lines().toList());
	}

	/**
	 * Checks that every section and item becomes a chunk, in order, between the normative
	 * instruction, the annex and the technical note.
	 *
	 * @param processor processor of the manual
	 * @param sample real manual
	 * @param code expected code
	 * @param name expected document name
	 * @param labels expected chunk labels
	 */
	@ParameterizedTest(name = "{2}")
	@MethodSource("manuals")
	void createsOneChunkPerSectionAndItem(BcbManualDocumentProcessor processor, SampleDocument sample, String code,
			String name, List<String> labels) {
		List<Chunk> chunks = processor.chunk(processor.extractText(sample.json()));

		assertThat(chunks).extracting(Chunk::section).containsExactlyElementsOf(labels);
	}

	/**
	 * Checks that no text is lost: the text rebuilt from the chunks, with each section title
	 * counted once, is exactly the text, line by line.
	 *
	 * @param processor processor of the manual
	 * @param sample real manual
	 * @param code expected code
	 * @param name expected document name
	 * @param labels expected chunk labels
	 */
	@ParameterizedTest(name = "{2}")
	@MethodSource("manuals")
	void losesNoText(BcbManualDocumentProcessor processor, SampleDocument sample, String code, String name,
			List<String> labels) {
		String text = processor.extractText(sample.json());

		List<String> expected = text.lines().filter(line -> !line.isBlank()).toList();
		assertThat(rebuild(processor.chunk(text))).containsExactlyElementsOf(expected);
	}

	/**
	 * Builds the expected labels: the normative instruction, the annex, the given sections
	 * and items, and the technical note.
	 *
	 * @param sectionsAndItems labels of the sections and items, in order
	 * @return all labels, in order
	 */
	private static List<String> labels(String... sectionsAndItems) {
		List<String> labels = new ArrayList<>(List.of("Normative instruction", "Annex"));
		labels.addAll(List.of(sectionsAndItems));
		labels.add("Technical note");
		return labels;
	}

	/**
	 * Lists the items of the Security Manual: sections 2 to 6 have only items.
	 *
	 * @return the label of section 1 and the items, in order
	 */
	private static String[] securityManualItems() {
		int[] itemsPerSection = { 0, 8, 30, 3, 5, 18 };
		List<String> labels = new ArrayList<>(List.of("1"));
		for (int section = 2; section <= itemsPerSection.length; section++) {
			for (int item = 1; item <= itemsPerSection[section - 1]; item++) {
				labels.add(section + "." + item);
			}
		}
		return labels.toArray(String[]::new);
	}

	/**
	 * Rebuilds the lines of the text from the chunks. Each item starts with the title of its
	 * section; the title is added only the first time it appears, because a section without
	 * text before its first item has no chunk of its own.
	 *
	 * @param chunks chunks of the manual
	 * @return the lines, in order
	 */
	private List<String> rebuild(List<Chunk> chunks) {
		List<String> lines = new ArrayList<>();
		String lastHeading = null;
		for (Chunk chunk : chunks) {
			List<String> chunkLines = chunk.text().lines().toList();
			String label = chunk.section();
			boolean isSection = Character.isDigit(label.charAt(0)) && !label.contains(".");
			boolean isItem = Character.isDigit(label.charAt(0)) && label.contains(".");
			if (isSection) {
				lastHeading = chunkLines.get(0);
			}
			if (isItem) {
				String heading = chunkLines.get(0);
				if (!heading.equals(lastHeading)) {
					lines.add(heading);
					lastHeading = heading;
				}
				lines.addAll(chunkLines.subList(1, chunkLines.size()));
			}
			else {
				lines.addAll(chunkLines);
			}
		}
		return lines;
	}

}
