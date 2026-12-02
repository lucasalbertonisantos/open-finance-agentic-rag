package com.openfinance.assistant.utils.extractor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;

import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link OpenApiReaderUtils}.
 */
class OpenApiReaderUtilsTest {

	private static final String SPECIFICATION = """
			openapi: 3.0.0
			paths:
			  /consents:
			    post:
			      requestBody:
			        $ref: '#/components/requestBodies/Consent'
			components:
			  requestBodies:
			    Consent:
			      $ref: '#/components/requestBodies/ConsentBody'
			    ConsentBody:
			      description: Pedido de consentimento
			  schemas:
			    Path~Name/With:
			      type: string
			""";

	private final OpenApiReaderUtils reader = new OpenApiReaderUtils();

	/**
	 * Checks that a specification is read as nested maps.
	 */
	@Test
	void readsTheSpecification() {
		Map<String, Object> root = reader.read(SPECIFICATION);

		assertThat(root).containsEntry("openapi", "3.0.0").containsKeys("paths", "components");
	}

	/**
	 * Checks that a chain of references is followed until the referenced content.
	 */
	@Test
	void followsAChainOfReferences() {
		Map<String, Object> root = reader.read(SPECIFICATION);
		Object body = reader.asMap(reader.asMap(reader.asMap(root.get("paths")).get("/consents")).get("post"))
			.get("requestBody");

		assertThat(reader.resolve(root, body)).containsEntry("description", "Pedido de consentimento");
		assertThat(reader.referenceName(body)).isEqualTo("Consent");
	}

	/**
	 * Checks that escaped characters of a reference are decoded.
	 */
	@Test
	void decodesEscapedCharacters() {
		Map<String, Object> root = reader.read(SPECIFICATION);

		Map<String, Object> schema = reader.resolve(root,
				Map.of("$ref", "#/components/schemas/Path~0Name~1With"));

		assertThat(schema).containsEntry("type", "string");
	}

	/**
	 * Checks that a node without reference is returned as it is.
	 */
	@Test
	void returnsANodeWithoutReference() {
		Map<String, Object> node = Map.of("type", "string");

		assertThat(reader.resolve(Map.of(), node)).isSameAs(node);
		assertThat(reader.referenceName(node)).isNull();
	}

	/**
	 * Checks that references to other files are rejected.
	 */
	@Test
	void rejectsExternalReferences() {
		assertThatThrownBy(() -> reader.resolve(Map.of(), Map.of("$ref", "other.yaml#/components/schemas/X")))
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("internal");
	}

	/**
	 * Checks that a reference to a missing component is rejected.
	 */
	@Test
	void rejectsMissingReferences() {
		Map<String, Object> root = reader.read(SPECIFICATION);

		assertThatThrownBy(() -> reader.resolve(root, Map.of("$ref", "#/components/schemas/Missing")))
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("not found");
	}

	/**
	 * Checks that circular references are rejected instead of looping forever.
	 */
	@Test
	void rejectsCircularReferences() {
		Map<String, Object> root = reader.read("""
				components:
				  schemas:
				    A:
				      $ref: '#/components/schemas/B'
				    B:
				      $ref: '#/components/schemas/A'
				""");

		assertThatThrownBy(() -> reader.resolve(root, Map.of("$ref", "#/components/schemas/A")))
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("Circular");
	}

	/**
	 * Checks that YAML tags that would create Java objects are rejected.
	 */
	@Test
	void rejectsTagsThatCreateJavaObjects() {
		assertThatThrownBy(() -> reader.read("file: !!java.io.File [\"/tmp\"]"))
			.isInstanceOf(IllegalArgumentException.class);
	}

	/**
	 * Checks that invalid YAML and YAML without keys are rejected.
	 */
	@Test
	void rejectsContentThatIsNotASpecification() {
		assertThatThrownBy(() -> reader.read("paths: [")).isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> reader.read("just a text")).isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("not an OpenAPI");
	}

}
