package com.openfinance.assistant;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Provides a temporary PostgreSQL database with pgvector for integration tests.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

	/**
	 * Creates the database container. Spring receives its connection details automatically.
	 *
	 * @param database name of the database
	 * @param username database user
	 * @param password database password
	 * @return the container, started by Spring
	 */
	@Bean
	@ServiceConnection
	PostgreSQLContainer postgresContainer(@Value("${test.database.name}") String database,
			@Value("${test.database.username}") String username,
			@Value("${test.database.password}") String password) {
		return new PostgreSQLContainer(
				DockerImageName.parse("pgvector/pgvector:0.8.0-pg17").asCompatibleSubstituteFor("postgres"))
			.withDatabaseName(database)
			.withUsername(username)
			.withPassword(password)
			.withStartupTimeout(Duration.ofMinutes(3));
	}

}
