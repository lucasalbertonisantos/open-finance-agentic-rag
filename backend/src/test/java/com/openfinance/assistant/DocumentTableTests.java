package com.openfinance.assistant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/**
 * Integration tests of the document table and its initial data. They require Docker.
 */
@Tag("integration")
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@ActiveProfiles("test")
class DocumentTableTests {

	@Autowired
	private JdbcTemplate jdbc;

	/**
	 * Checks that the ten covered documents are registered as planned.
	 */
	@Test
	void registersTheCoveredDocumentsAsPlanned() {
		List<String> codes = jdbc.queryForList("SELECT code FROM document WHERE status = 'PLANNED'", String.class);

		assertThat(codes).containsExactlyInAnyOrder("RES_CONJ_1", "CIRC_4015", "RES_BCB_32", "MANUAL_APIS",
				"MANUAL_SECURITY", "MANUAL_SCOPE", "MANUAL_CX", "API_CONSENTS", "API_ACCOUNTS", "API_RESOURCES");
	}

	/**
	 * Checks that accented names are stored correctly.
	 */
	@Test
	void keepsAccentsInNames() {
		String name = jdbc.queryForObject("SELECT name FROM document WHERE code = 'RES_CONJ_1'", String.class);

		assertThat(name).isEqualTo("Resolução Conjunta nº 1/2020");
	}

	/**
	 * Checks that the database rejects an unknown status.
	 */
	@Test
	void rejectsAnUnknownStatus() {
		assertThatThrownBy(() -> jdbc.update("UPDATE document SET status = 'OTHER' WHERE code = 'RES_CONJ_1'"))
			.isInstanceOf(DataIntegrityViolationException.class);
	}

}
