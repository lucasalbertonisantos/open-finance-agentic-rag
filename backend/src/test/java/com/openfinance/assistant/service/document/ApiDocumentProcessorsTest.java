package com.openfinance.assistant.service.document;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import com.openfinance.assistant.model.Chunk;
import com.openfinance.assistant.service.OpenApiChunkerService;
import com.openfinance.assistant.service.SampleDocument;
import com.openfinance.assistant.utils.extractor.OpenApiReaderUtils;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Unit tests for the three API processors, with the real specifications. The expected
 * operations and number of schemas were found with another program that reads the YAML
 * directly.
 */
class ApiDocumentProcessorsTest {

	private static final OpenApiReaderUtils READER = new OpenApiReaderUtils();

	private static final OpenApiChunkerService CHUNKER = new OpenApiChunkerService(READER);

	/**
	 * Lists each processor with its specification, code, name, operations, number of schemas
	 * and overview sections.
	 *
	 * @return the arguments of the parameterized tests
	 */
	static Stream<Arguments> apis() {
		return Stream.of(
				Arguments.of(new ApiConsentsDocumentProcessor(CHUNKER), SampleDocument.API_CONSENTS, "API_CONSENTS",
						"API Consents - Open Finance Brasil",
						List.of("POST /consents", "GET /consents/{consentId}", "DELETE /consents/{consentId}",
								"GET /consents/{consentId}/extensions", "POST /consents/{consentId}/extends"),
						24, List.of("Overview", "Overview: Orientações importantes")),
				Arguments.of(new ApiAccountsDocumentProcessor(CHUNKER), SampleDocument.API_ACCOUNTS, "API_ACCOUNTS",
						"API Accounts - Open Finance Brasil",
						List.of("GET /accounts", "GET /accounts/{accountId}", "GET /accounts/{accountId}/balances",
								"GET /accounts/{accountId}/transactions", "GET /accounts/{accountId}/transactions-current",
								"GET /accounts/{accountId}/overdraft-limits", "GET /accounts/{accountId}/reserved-balances"),
						33, accountsOverview()),
				Arguments.of(new ApiResourcesDocumentProcessor(CHUNKER), SampleDocument.API_RESOURCES, "API_RESOURCES",
						"API Resources - Open Finance Brasil", List.of("GET /resources"), 7,
						List.of("Overview", "Overview: Orientações importantes",
								"Overview: Orientações importantes > Status previstos para os recursos listados na API Resources",
								"Overview: Orientações importantes > Permissions necessárias para a API Resources > `/resources`")));
	}

	/**
	 * Checks the code and the document name, and that the stored text is the published YAML.
	 *
	 * @param processor processor of the API
	 * @param sample real specification
	 * @param code expected code
	 * @param name expected document name
	 * @param operations expected operations
	 * @param schemas expected number of schemas
	 * @param overview expected overview sections
	 */
	@ParameterizedTest(name = "{2}")
	@MethodSource("apis")
	void matchesTheDocumentTable(OpenApiDocumentProcessor processor, SampleDocument sample, String code, String name,
			List<String> operations, int schemas, List<String> overview) {
		String text = processor.extractText(sample.yaml());

		assertThat(processor.code()).isEqualTo(code);
		assertThat(text).isEqualTo(new String(sample.yaml(), StandardCharsets.UTF_8));
		assertThat(processor.chunk(text)).extracting(Chunk::document).containsOnly(name);
	}

	/**
	 * Checks the overview sections, one chunk per operation, one per schema and the security
	 * schemes, in this order.
	 *
	 * @param processor processor of the API
	 * @param sample real specification
	 * @param code expected code
	 * @param name expected document name
	 * @param operations expected operations
	 * @param schemas expected number of schemas
	 * @param overview expected overview sections
	 */
	@ParameterizedTest(name = "{2}")
	@MethodSource("apis")
	void createsOneChunkPerOperationAndSchema(OpenApiDocumentProcessor processor, SampleDocument sample, String code,
			String name, List<String> operations, int schemas, List<String> overview) {
		List<String> labels = processor.chunk(processor.extractText(sample.yaml()))
			.stream()
			.map(Chunk::section)
			.toList();

		List<String> expectedStart = new ArrayList<>(overview);
		expectedStart.addAll(operations);
		assertThat(labels.subList(0, expectedStart.size())).containsExactlyElementsOf(expectedStart);
		assertThat(labels).filteredOn(label -> label.startsWith("Schema: ")).hasSize(schemas);
		assertThat(labels.getLast()).isEqualTo("Security schemes");
		assertThat(labels).hasSize(overview.size() + operations.size() + schemas + 1);
	}

	/**
	 * Checks that no text is lost: every description, summary and allowed value of the
	 * specification, and every line of its general description, is in some chunk.
	 *
	 * @param processor processor of the API
	 * @param sample real specification
	 * @param code expected code
	 * @param name expected document name
	 * @param operations expected operations
	 * @param schemas expected number of schemas
	 * @param overview expected overview sections
	 */
	@ParameterizedTest(name = "{2}")
	@MethodSource("apis")
	void losesNoText(OpenApiDocumentProcessor processor, SampleDocument sample, String code, String name,
			List<String> operations, int schemas, List<String> overview) {
		String yaml = processor.extractText(sample.yaml());
		String chunks = singleSpaced(String.join(" ", processor.chunk(yaml).stream().map(Chunk::text).toList()));

		Map<String, Object> root = READER.read(yaml);
		List<String> texts = new ArrayList<>();
		collectTexts(root, false, texts);
		String overviewText = String.valueOf(READER.asMap(root.get("info")).get("description"));
		overviewText.lines().filter(line -> !line.isBlank()).map(this::withoutHeadingMarks).forEach(texts::add);

		assertThat(texts).isNotEmpty().allSatisfy(text -> assertThat(chunks).contains(singleSpaced(text)));
	}

	/**
	 * Lists the overview sections of the accounts API, one per endpoint for permissions.
	 *
	 * @return the expected overview labels
	 */
	private static List<String> accountsOverview() {
		String permissions = "Overview: Orientações > Permissions necessárias para a API Accounts";
		List<String> labels = new ArrayList<>(List.of("Overview", "Overview: Orientações", permissions));
		for (String path : List.of("/accounts", "/accounts/{accountId}", "/accounts/{accountId}/balances",
				"/accounts/{accountId}/transactions", "/accounts/{accountId}/transactions-current",
				"/accounts/{accountId}/overdraft-limits", "/accounts/{accountId}/reserved-balances")) {
			labels.add(permissions + " > `" + path + "`");
		}
		labels.add("Overview: Orientações > Data de imutabilidade por tipo de transação​");
		return labels;
	}

	/**
	 * Collects the descriptions, summaries and allowed values of a node and its children,
	 * except the general description, which is checked line by line.
	 *
	 * @param node node of the specification
	 * @param isInfo whether the node is the {@code info} section
	 * @param texts list that receives the texts
	 */
	private void collectTexts(Object node, boolean isInfo, List<String> texts) {
		if (node instanceof Map<?, ?> map) {
			for (Map.Entry<?, ?> entry : map.entrySet()) {
				String key = String.valueOf(entry.getKey());
				boolean isText = key.equals("description") || key.equals("summary");
				if (isText && entry.getValue() instanceof String text && !text.isBlank() && !isInfo) {
					texts.add(text);
				}
				else if (key.equals("enum")) {
					READER.asList(entry.getValue()).forEach(value -> texts.add(String.valueOf(value)));
				}
				else {
					collectTexts(entry.getValue(), key.equals("info"), texts);
				}
			}
		}
		else if (node instanceof List<?> list) {
			list.forEach(child -> collectTexts(child, false, texts));
		}
	}

	/**
	 * Removes the {@code #} marks of a Markdown heading line.
	 *
	 * @param line line of the general description
	 * @return the line without heading marks
	 */
	private String withoutHeadingMarks(String line) {
		String stripped = line.strip();
		int level = 0;
		while (level < stripped.length() && stripped.charAt(level) == '#') {
			level++;
		}
		return stripped.substring(level).strip();
	}

	/**
	 * Replaces each sequence of spaces and line breaks by one space.
	 *
	 * @param text text to normalize
	 * @return the text with single spaces
	 */
	private String singleSpaced(String text) {
		return String.join(" ", text.strip().split("\\s+"));
	}

}
