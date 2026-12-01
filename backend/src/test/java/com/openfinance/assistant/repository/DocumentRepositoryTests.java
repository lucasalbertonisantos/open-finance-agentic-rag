package com.openfinance.assistant.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;

import com.openfinance.assistant.TestcontainersConfiguration;
import com.openfinance.assistant.entity.Document;
import com.openfinance.assistant.entity.DocumentStatus;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

/**
 * Integration tests of {@link DocumentRepository}. They require Docker. Each test is rolled
 * back, so the registered documents stay unchanged.
 */
@Tag("integration")
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DocumentRepositoryTests {

	@Autowired
	private DocumentRepository repository;

	/**
	 * Checks that the columns of a registered document are mapped to the entity.
	 */
	@Test
	void findsADocumentByCode() {
		Document document = repository.findByCode("RES_CONJ_1").orElseThrow();

		assertThat(document.getName()).isEqualTo("Resolução Conjunta nº 1/2020");
		assertThat(document.getVersion()).isEqualTo("v10");
		assertThat(document.getPublishedAt()).isEqualTo(LocalDate.of(2020, 5, 5));
		assertThat(document.getAmendedAt()).isEqualTo(LocalDate.of(2026, 10, 26));
		assertThat(document.getStatus()).isEqualTo(DocumentStatus.PLANNED);
	}

	/**
	 * Checks that an unknown code returns no document.
	 */
	@Test
	void findsNothingForAnUnknownCode() {
		assertThat(repository.findByCode("UNKNOWN")).isEmpty();
	}

	/**
	 * Checks that only documents in the given status are returned.
	 */
	@Test
	void findsDocumentsByStatus() {
		assertThat(repository.findByStatus(DocumentStatus.PLANNED)).hasSize(10);
		assertThat(repository.findByStatus(DocumentStatus.ACTIVE)).isEmpty();
	}

	/**
	 * Checks that changing a document stores the change and its update time.
	 */
	@Test
	void updatesTheUpdateTimeWhenADocumentChanges() {
		Document document = repository.findByCode("RES_CONJ_1").orElseThrow();
		Instant previousUpdate = document.getUpdatedAt();

		document.setStatus(DocumentStatus.REVIEW);
		document.setContentHash("a".repeat(64));
		repository.saveAndFlush(document);

		assertThat(document.getUpdatedAt()).isAfter(previousUpdate);
		assertThat(repository.findByStatus(DocumentStatus.REVIEW)).containsExactly(document);
	}

}
