package com.openfinance.assistant;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@Tag("integration")
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@ActiveProfiles("test")
class ApplicationTests {

	@Autowired
	private JdbcTemplate jdbc;

	@Test
	void ranksTheClosestVectorFirst() {
		String closest = jdbc.queryForObject(
				"SELECT name FROM (VALUES ('far', '[0,1]'::vector), ('near', '[1,0.1]'::vector)) AS t(name, embedding) "
						+ "ORDER BY embedding <=> '[1,0]'::vector LIMIT 1",
				String.class);

		assertThat(closest).isEqualTo("near");
	}

}
