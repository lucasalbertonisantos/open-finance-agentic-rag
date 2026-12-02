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

}
