package com.openfinance.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import com.openfinance.assistant.model.Chunk;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link BcbManualChunkerService}, with a small manual that has the same
 * layout as the real ones.
 */
class BcbManualChunkerServiceTest {

	private static final String DOCUMENT = "Sample manual";

	private static final String MANUAL = """
			INSTRUÇÃO NORMATIVA BCB Nº 1
			Art. 1º Divulga o manual.
			ANEXO À INSTRUÇÃO NORMATIVA BCB Nº 1
			Sumário de alterações
			1. Introdução
			Este manual detalha os requisitos.
			2. Governança
			2.1 As instituições devem adotar controles:
			I - controle de acesso;
			II - registro de eventos.
			2.1.1 O registro deve ser mantido por 5 anos.
			3. Proteção
			3.1 As APIs devem ser protegidas.
			1. não, 2. sim.
			4. o prazo do consentimento;
			Brasília, 2 de abril de 2026.
			NOTA 227/2026-BCB/DENOR
			1. A presente Nota fundamenta a proposta.
			""";

	private final BcbManualChunkerService chunker = new BcbManualChunkerService();

	/**
	 * Checks the chunks of each part of the manual, in order.
	 */
	@Test
	void splitsEachPartOfTheManual() {
		List<Chunk> chunks = chunker.chunk(DOCUMENT, MANUAL);

		assertThat(chunks).extracting(Chunk::section)
			.containsExactly("Normative instruction", "Annex", "1", "2.1", "2.1.1", "3.1", "Technical note");
		assertThat(chunks).extracting(Chunk::document).containsOnly(DOCUMENT);
	}

	/**
	 * Checks that an item keeps the title of its section and the lines that follow it.
	 */
	@Test
	void keepsTheSectionTitleAndTheFollowingLinesInEachItem() {
		Chunk item = chunker.chunk(DOCUMENT, MANUAL).get(3);

		assertThat(item.text()).isEqualTo(
				"2. Governança\n2.1 As instituições devem adotar controles:\nI - controle de acesso;\nII - registro de eventos.");
	}

	/**
	 * Checks that numbered list entries are not taken as sections, and stay in their item.
	 */
	@Test
	void doesNotTakeNumberedListsAsSections() {
		Chunk item = chunker.chunk(DOCUMENT, MANUAL).get(5);

		assertThat(item.text())
			.isEqualTo("3. Proteção\n3.1 As APIs devem ser protegidas.\n1. não, 2. sim.\n4. o prazo do consentimento;");
	}

	/**
	 * Checks that the technical note starts at the date line before it, so its numbered
	 * paragraphs are not taken as sections.
	 */
	@Test
	void keepsTheTechnicalNoteTogether() {
		Chunk note = chunker.chunk(DOCUMENT, MANUAL).getLast();

		assertThat(note.text()).isEqualTo(
				"Brasília, 2 de abril de 2026.\nNOTA 227/2026-BCB/DENOR\n1. A presente Nota fundamenta a proposta.");
	}

	/**
	 * Checks that a text without the annex is rejected, because its layout changed.
	 */
	@Test
	void rejectsATextWithoutAnnex() {
		String text = "Art. 1º Texto.\n1. Introdução\nNOTA 1/2026-BCB/DENOR";

		assertThatThrownBy(() -> chunker.chunk(DOCUMENT, text)).isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining(DOCUMENT);
	}

	/**
	 * Checks that a text without the technical note is rejected, because its layout changed.
	 */
	@Test
	void rejectsATextWithoutTechnicalNote() {
		String text = "ANEXO\n1. Introdução\nTexto.";

		assertThatThrownBy(() -> chunker.chunk(DOCUMENT, text)).isInstanceOf(IllegalArgumentException.class);
	}

	/**
	 * Checks that blank lines are ignored and that a text starting at the annex has no chunk
	 * for the normative instruction. Without a date line, the note starts at its own line.
	 */
	@Test
	void ignoresBlankLinesAndAnEmptyNormativeInstruction() {
		String text = "\nANEXO\n\n1. Introdução\nTexto.\n\nAssinatura\nNOTA 1/2026-BCB/DENOR\nNota.";

		List<Chunk> chunks = chunker.chunk(DOCUMENT, text);

		assertThat(chunks).extracting(Chunk::section).containsExactly("Annex", "1", "Technical note");
		assertThat(chunks.getFirst().text()).isEqualTo("ANEXO");
		assertThat(chunks.get(1).text()).isEqualTo("1. Introdução\nTexto.\nAssinatura");
		assertThat(chunks.getLast().text()).isEqualTo("NOTA 1/2026-BCB/DENOR\nNota.");
	}

	/**
	 * Checks lines that look like section titles but are not: a number without title, a
	 * number without dot, a list entry with a semicolon and a title longer than the limit.
	 */
	@Test
	void doesNotTakeTheseLinesAsSections() {
		String longTitle = "2. " + "A".repeat(200);
		String text = "ANEXO\n1. Introdução\n2. \n2 Sem ponto\n2. Valor do pagamento;\n" + longTitle + "\nNOTA 1/2026";

		List<Chunk> chunks = chunker.chunk(DOCUMENT, text);

		assertThat(chunks).extracting(Chunk::section).containsExactly("Annex", "1", "Technical note");
		assertThat(chunks.get(1).text())
			.isEqualTo("1. Introdução\n2. \n2 Sem ponto\n2. Valor do pagamento;\n" + longTitle);
	}

	/**
	 * Checks lines that look like items but are not: a number of another section, a number
	 * with letters, a number with an empty part and a number alone.
	 */
	@Test
	void doesNotTakeTheseLinesAsItems() {
		String text = "ANEXO\n1. Governança\n1.1 Item válido.\n4.1 Item de outra seção.\n1.a Não é item.\n"
				+ "1..1 Não é item.\n1.2\nNOTA 1/2026";

		List<Chunk> chunks = chunker.chunk(DOCUMENT, text);

		assertThat(chunks).extracting(Chunk::section).containsExactly("Annex", "1.1", "Technical note");
		assertThat(chunks.get(1).text()).isEqualTo("1. Governança\n1.1 Item válido.\n4.1 Item de outra seção.\n"
				+ "1.a Não é item.\n1..1 Não é item.\n1.2");
	}

	/**
	 * Checks lines that start with {@code NOTA} but do not start the technical note.
	 */
	@Test
	void doesNotTakeTheseLinesAsTheTechnicalNote() {
		String text = "ANEXO\n1. Introdução\nNOTA importante sobre o item.\nNOTA \nNOTA 1/2026";

		List<Chunk> chunks = chunker.chunk(DOCUMENT, text);

		assertThat(chunks.get(1).text()).isEqualTo("1. Introdução\nNOTA importante sobre o item.\nNOTA ");
		assertThat(chunks.getLast().text()).isEqualTo("NOTA 1/2026");
	}

	/**
	 * Checks that a technical note before the annex is rejected, because the layout changed.
	 */
	@Test
	void rejectsANoteBeforeTheAnnex() {
		String text = "NOTA 1/2026-BCB/DENOR\nANEXO\n1. Introdução";

		assertThatThrownBy(() -> chunker.chunk(DOCUMENT, text)).isInstanceOf(IllegalArgumentException.class);
	}

}
