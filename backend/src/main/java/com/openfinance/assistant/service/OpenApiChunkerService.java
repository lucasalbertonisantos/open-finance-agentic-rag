package com.openfinance.assistant.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.openfinance.assistant.model.Chunk;
import com.openfinance.assistant.utils.extractor.OpenApiReaderUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Splits an OpenAPI specification into readable text chunks:
 * <ul>
 * <li>the general description, one chunk per heading, with the titles of its parent
 * headings; the first one also has the servers and tags;</li>
 * <li>one chunk per operation, such as {@code GET /accounts/{accountId}/balances}, with its
 * security, parameters, request body and responses, references resolved;</li>
 * <li>one chunk per schema, with its fields, types and allowed values;</li>
 * <li>one chunk with the security schemes.</li>
 * </ul>
 * Text is used instead of YAML because embeddings represent sentences better than keys and
 * indentation.
 */
@Service
@RequiredArgsConstructor
public class OpenApiChunkerService {

	static final String OVERVIEW = "Overview";

	static final String SCHEMA_PREFIX = "Schema: ";

	static final String SECURITY_SCHEMES = "Security schemes";

	private static final Set<String> METHODS = Set.of("get", "put", "post", "delete", "options", "head", "patch",
			"trace");

	private static final List<String> COMPOSITIONS = List.of("allOf", "oneOf", "anyOf");

	private static final String INDENT = "  ";

	private final OpenApiReaderUtils reader;

	/**
	 * Splits a specification into chunks.
	 *
	 * @param document name of the API, kept in every chunk for citation
	 * @param yaml content of the specification
	 * @return the overview, operation, schema and security chunks, in this order
	 * @throws IllegalArgumentException if the content is not a valid specification
	 */
	public List<Chunk> chunk(String document, String yaml) {
		Map<String, Object> root = reader.read(yaml);
		List<Chunk> chunks = new ArrayList<>();
		chunks.addAll(overviewChunks(document, root));
		chunks.addAll(operationChunks(document, root));
		chunks.addAll(schemaChunks(document, root));
		Chunk security = securityChunk(document, root);
		if (security != null) {
			chunks.add(security);
		}
		return chunks;
	}

	/**
	 * Splits the general description by its Markdown headings. The first chunk has the title
	 * and version of the API, its servers and tags, and each chunk starts with the titles of
	 * its parent headings.
	 *
	 * @param document name of the API
	 * @param root whole specification
	 * @return the overview chunks
	 */
	private List<Chunk> overviewChunks(String document, Map<String, Object> root) {
		Map<String, Object> info = reader.asMap(root.get("info"));
		List<Chunk> chunks = new ArrayList<>();
		List<String> headings = new ArrayList<>();
		List<String> content = new ArrayList<>(List.of(text(info.get("title")) + " " + text(info.get("version"))));
		for (Object node : reader.asList(root.get("servers"))) {
			Map<String, Object> server = reader.asMap(node);
			content.add("Server: " + text(server.get("url")) + " - " + text(server.get("description")));
		}
		for (Object node : reader.asList(root.get("tags"))) {
			Map<String, Object> tag = reader.asMap(node);
			content.add("Tag: " + text(tag.get("name")) + " - " + text(tag.get("description")));
		}
		for (String line : text(info.get("description")).lines().toList()) {
			if (isHeading(line)) {
				addOverviewChunk(chunks, document, headings, content);
				int level = headingLevel(line);
				while (headings.size() >= level) {
					headings.removeLast();
				}
				while (headings.size() < level - 1) {
					headings.add("");
				}
				headings.add(headingText(line));
				content = new ArrayList<>();
			}
			else if (!line.isBlank()) {
				content.add(line.strip());
			}
		}
		addOverviewChunk(chunks, document, headings, content);
		return chunks;
	}

	/**
	 * Adds an overview chunk, unless its section has no text of its own.
	 *
	 * @param chunks list that receives the chunk
	 * @param document name of the API
	 * @param headings titles of the current heading and its parents
	 * @param content lines of the section
	 */
	private void addOverviewChunk(List<Chunk> chunks, String document, List<String> headings, List<String> content) {
		if (content.isEmpty()) {
			return;
		}
		List<String> titles = headings.stream().filter(title -> !title.isEmpty()).toList();
		String label = titles.isEmpty() ? OVERVIEW : OVERVIEW + ": " + String.join(" > ", titles);
		List<String> lines = new ArrayList<>(titles);
		lines.addAll(content);
		chunks.add(new Chunk(document, label, String.join("\n", lines)));
	}

	/**
	 * Creates one chunk per operation.
	 *
	 * @param document name of the API
	 * @param root whole specification
	 * @return the operation chunks, in the order of the specification
	 */
	private List<Chunk> operationChunks(String document, Map<String, Object> root) {
		List<Chunk> chunks = new ArrayList<>();
		for (Map.Entry<String, Object> path : reader.asMap(root.get("paths")).entrySet()) {
			for (Map.Entry<String, Object> operation : reader.asMap(path.getValue()).entrySet()) {
				if (METHODS.contains(operation.getKey())) {
					String label = operation.getKey().toUpperCase() + " " + path.getKey();
					List<String> lines = describeOperation(root, label, reader.asMap(operation.getValue()));
					chunks.add(new Chunk(document, label, String.join("\n", lines)));
				}
			}
		}
		return chunks;
	}

	/**
	 * Describes an operation in text.
	 *
	 * @param root whole specification
	 * @param label method and path of the operation
	 * @param operation operation node
	 * @return the lines of the description
	 */
	private List<String> describeOperation(Map<String, Object> root, String label, Map<String, Object> operation) {
		List<String> lines = new ArrayList<>(List.of(label));
		addIfPresent(lines, "Summary: ", operation.get("summary"));
		addIfPresent(lines, "Description: ", operation.get("description"));
		addIfPresent(lines, "Operation ID: ", operation.get("operationId"));
		for (Object requirement : reader.asList(operation.get("security"))) {
			for (Map.Entry<String, Object> scheme : reader.asMap(requirement).entrySet()) {
				lines.add("Security: " + scheme.getKey() + " (scopes: " + joined(scheme.getValue()) + ")");
			}
		}
		describeParameters(root, operation, lines);
		describeRequestBody(root, operation, lines);
		describeResponses(root, operation, lines);
		return lines;
	}

	/**
	 * Describes the parameters of an operation.
	 *
	 * @param root whole specification
	 * @param operation operation node
	 * @param lines lines that receive the description
	 */
	private void describeParameters(Map<String, Object> root, Map<String, Object> operation, List<String> lines) {
		List<Object> parameters = reader.asList(operation.get("parameters"));
		if (parameters.isEmpty()) {
			return;
		}
		lines.add("Parameters:");
		for (Object node : parameters) {
			Map<String, Object> parameter = reader.resolve(root, node);
			String required = Boolean.TRUE.equals(parameter.get("required")) ? "required" : "optional";
			lines.add("- " + text(parameter.get("name")) + " (" + text(parameter.get("in")) + ", " + required + ")"
					+ withDescription(parameter.get("description"))
					+ allowedValues(reader.resolve(root, parameter.get("schema"))));
		}
	}

	/**
	 * Describes the request body of an operation.
	 *
	 * @param root whole specification
	 * @param operation operation node
	 * @param lines lines that receive the description
	 */
	private void describeRequestBody(Map<String, Object> root, Map<String, Object> operation, List<String> lines) {
		if (operation.get("requestBody") == null) {
			return;
		}
		Map<String, Object> body = reader.resolve(root, operation.get("requestBody"));
		lines.add("Request body: " + text(body.get("description")) + contentSchemas(body));
	}

	/**
	 * Describes the responses of an operation, with their headers.
	 *
	 * @param root whole specification
	 * @param operation operation node
	 * @param lines lines that receive the description
	 */
	private void describeResponses(Map<String, Object> root, Map<String, Object> operation, List<String> lines) {
		Map<String, Object> responses = reader.asMap(operation.get("responses"));
		if (responses.isEmpty()) {
			return;
		}
		lines.add("Responses:");
		for (Map.Entry<String, Object> entry : responses.entrySet()) {
			Map<String, Object> response = reader.resolve(root, entry.getValue());
			lines.add("- " + entry.getKey() + ": " + text(response.get("description")) + contentSchemas(response));
			describeInlineContentSchemas(response, lines);
			for (Map.Entry<String, Object> header : reader.asMap(response.get("headers")).entrySet()) {
				Map<String, Object> resolved = reader.resolve(root, header.getValue());
				lines.add(INDENT + "Header " + header.getKey() + ": " + text(resolved.get("description")));
			}
		}
	}

	/**
	 * Describes the schemas written directly in the content of a response, without a
	 * reference, so that their fields are not lost.
	 *
	 * @param response response node
	 * @param lines lines that receive the description
	 */
	private void describeInlineContentSchemas(Map<String, Object> response, List<String> lines) {
		for (Object mediaType : reader.asMap(response.get("content")).values()) {
			Object schema = reader.asMap(mediaType).get("schema");
			if (schema != null && reader.referenceName(schema) == null) {
				describeSchema(reader.asMap(schema), INDENT, lines);
			}
		}
	}

	/**
	 * Lists the schemas of the content of a request body or response.
	 *
	 * @param node request body or response
	 * @return the schemas, such as {@code  (schema ResponseConsent)}, or an empty text
	 */
	private String contentSchemas(Map<String, Object> node) {
		List<String> schemas = new ArrayList<>();
		for (Object mediaType : reader.asMap(node.get("content")).values()) {
			String type = typeOf(reader.asMap(mediaType).get("schema"));
			if (!type.isEmpty() && !schemas.contains(type)) {
				schemas.add(type);
			}
		}
		return schemas.isEmpty() ? "" : " (schema " + String.join(", ", schemas) + ")";
	}

	/**
	 * Creates one chunk per schema.
	 *
	 * @param document name of the API
	 * @param root whole specification
	 * @return the schema chunks, in the order of the specification
	 */
	private List<Chunk> schemaChunks(String document, Map<String, Object> root) {
		List<Chunk> chunks = new ArrayList<>();
		Map<String, Object> schemas = reader.asMap(reader.asMap(root.get("components")).get("schemas"));
		for (Map.Entry<String, Object> schema : schemas.entrySet()) {
			String label = SCHEMA_PREFIX + schema.getKey();
			List<String> lines = new ArrayList<>(List.of(label));
			describeSchema(reader.asMap(schema.getValue()), "", lines);
			chunks.add(new Chunk(document, label, String.join("\n", lines)));
		}
		return chunks;
	}

	/**
	 * Describes a schema: description, type, required fields, allowed values, compositions
	 * and properties. Inline objects are described inside their parent.
	 *
	 * @param schema schema node
	 * @param indent indentation of the lines
	 * @param lines lines that receive the description
	 */
	private void describeSchema(Map<String, Object> schema, String indent, List<String> lines) {
		addIfPresent(lines, indent + "Description: ", schema.get("description"));
		addIfPresent(lines, indent + "Type: ", schema.get("type"));
		if (schema.get("required") != null) {
			lines.add(indent + "Required: " + joined(schema.get("required")));
		}
		if (schema.get("enum") != null) {
			lines.add(indent + "Values: " + joined(schema.get("enum")));
		}
		for (String composition : COMPOSITIONS) {
			describeComposition(reader.asList(schema.get(composition)), composition, indent, lines);
		}
		Map<String, Object> properties = reader.asMap(schema.get("properties"));
		if (!properties.isEmpty()) {
			lines.add(indent + "Properties:");
			for (Map.Entry<String, Object> property : properties.entrySet()) {
				describeProperty(property.getKey(), property.getValue(), indent + INDENT, lines);
			}
		}
		Map<String, Object> items = reader.asMap(schema.get("items"));
		if (schema.get("properties") == null && !items.isEmpty() && reader.referenceName(items) == null) {
			lines.add(indent + "Items:");
			describeSchema(items, indent + INDENT, lines);
		}
	}

	/**
	 * Describes the members of an {@code allOf}, {@code oneOf} or {@code anyOf}.
	 *
	 * @param members members of the composition
	 * @param composition name of the composition
	 * @param indent indentation of the lines
	 * @param lines lines that receive the description
	 */
	private void describeComposition(List<Object> members, String composition, String indent, List<String> lines) {
		if (members.isEmpty()) {
			return;
		}
		lines.add(indent + composition + ":");
		for (Object member : members) {
			String name = reader.referenceName(member);
			if (name != null) {
				lines.add(indent + "- " + name);
			}
			else {
				lines.add(indent + "- inline schema");
				describeSchema(reader.asMap(member), indent + INDENT, lines);
			}
		}
	}

	/**
	 * Describes a property of a schema. A property with an inline object or with inline
	 * array items is described with its own fields.
	 *
	 * @param name name of the property
	 * @param node property node
	 * @param indent indentation of the lines
	 * @param lines lines that receive the description
	 */
	private void describeProperty(String name, Object node, String indent, List<String> lines) {
		Map<String, Object> property = reader.asMap(node);
		String type = typeOf(property);
		String typeText = type.isEmpty() ? "" : " (" + type + ")";
		lines.add(indent + "- " + name + typeText + withDescription(property.get("description"))
				+ allowedValues(property));
		Map<String, Object> items = reader.asMap(property.get("items"));
		boolean inlineObject = reader.referenceName(property) == null && (property.get("properties") != null
				|| COMPOSITIONS.stream().anyMatch(property::containsKey));
		if (inlineObject) {
			describeSchema(withoutDescriptionAndEnum(property), indent + INDENT, lines);
		}
		else if (!items.isEmpty() && reader.referenceName(items) == null) {
			describeSchema(items, indent + INDENT, lines);
		}
	}

	/**
	 * Copies a schema without its description and allowed values, which are already in the
	 * line of the property.
	 *
	 * @param schema schema node
	 * @return the schema without description and allowed values
	 */
	private Map<String, Object> withoutDescriptionAndEnum(Map<String, Object> schema) {
		Map<String, Object> copy = new LinkedHashMap<>(schema);
		copy.remove("description");
		copy.remove("enum");
		return copy;
	}

	/**
	 * Creates the chunk with the security schemes and their scopes.
	 *
	 * @param document name of the API
	 * @param root whole specification
	 * @return the chunk, or {@code null} if there are no security schemes
	 */
	private Chunk securityChunk(String document, Map<String, Object> root) {
		Map<String, Object> schemes = reader.asMap(reader.asMap(root.get("components")).get("securitySchemes"));
		if (schemes.isEmpty()) {
			return null;
		}
		List<String> lines = new ArrayList<>(List.of(SECURITY_SCHEMES));
		for (Map.Entry<String, Object> entry : schemes.entrySet()) {
			Map<String, Object> scheme = reader.asMap(entry.getValue());
			lines.add("- " + entry.getKey() + " (" + text(scheme.get("type")) + "): " + text(scheme.get("description")));
			for (Map.Entry<String, Object> flow : reader.asMap(scheme.get("flows")).entrySet()) {
				lines.add(INDENT + "Flow " + flow.getKey() + ":");
				for (Map.Entry<String, Object> scope : reader.asMap(reader.asMap(flow.getValue()).get("scopes"))
					.entrySet()) {
					lines.add(INDENT + INDENT + "Scope " + scope.getKey() + ": " + text(scope.getValue()));
				}
			}
		}
		return new Chunk(document, SECURITY_SCHEMES, String.join("\n", lines));
	}

	/**
	 * Describes the type of a schema, such as {@code string}, {@code CreateConsent} or
	 * {@code array of AccountData}.
	 *
	 * @param node schema node
	 * @return the type, or an empty text if unknown
	 */
	private String typeOf(Object node) {
		String reference = reader.referenceName(node);
		if (reference != null) {
			return reference;
		}
		Map<String, Object> schema = reader.asMap(node);
		String type = text(schema.get("type"));
		if (type.equals("array")) {
			String items = typeOf(schema.get("items"));
			return items.isEmpty() ? "array" : "array of " + items;
		}
		String format = text(schema.get("format"));
		return format.isEmpty() ? type : type + ", " + format;
	}

	/**
	 * Formats the description of a parameter or property after its name.
	 *
	 * @param description description node
	 * @return the description, such as {@code : Tipo da conta}, or an empty text
	 */
	private String withDescription(Object description) {
		String text = text(description).strip();
		return text.isEmpty() ? "" : ": " + text;
	}

	/**
	 * Lists the allowed values of a schema.
	 *
	 * @param schema schema node
	 * @return the values, such as {@code ; values: A, B}, or an empty text
	 */
	private String allowedValues(Map<String, Object> schema) {
		return schema.get("enum") == null ? "" : "; values: " + joined(schema.get("enum"));
	}

	/**
	 * Checks whether a line of the general description is a Markdown heading.
	 *
	 * @param line line of the description
	 * @return {@code true} for lines such as {@code ## Permissions}
	 */
	private boolean isHeading(String line) {
		String stripped = line.strip();
		return stripped.startsWith("#") && headingLevel(line) < stripped.length()
				&& stripped.charAt(headingLevel(line)) == ' ';
	}

	/**
	 * Counts the {@code #} that start a heading.
	 *
	 * @param line heading line
	 * @return the level of the heading, starting at 1
	 */
	private int headingLevel(String line) {
		String stripped = line.strip();
		int level = 0;
		while (level < stripped.length() && stripped.charAt(level) == '#') {
			level++;
		}
		return level;
	}

	/**
	 * Returns the text of a heading, without the {@code #}.
	 *
	 * @param line heading line
	 * @return the title
	 */
	private String headingText(String line) {
		return line.strip().substring(headingLevel(line)).strip();
	}

	/**
	 * Adds a line with a prefix and a value, unless the value is missing or blank.
	 *
	 * @param lines lines that receive the new line
	 * @param prefix text before the value
	 * @param value value of the node
	 */
	private void addIfPresent(List<String> lines, String prefix, Object value) {
		String text = text(value);
		if (!text.isBlank()) {
			lines.add(prefix + text.strip());
		}
	}

	/**
	 * Joins the elements of a list node with commas.
	 *
	 * @param node list node
	 * @return the elements separated by commas
	 */
	private String joined(Object node) {
		return String.join(", ", reader.asList(node).stream().map(this::text).toList());
	}

	/**
	 * Converts a node to text.
	 *
	 * @param value value of the node
	 * @return the text, or an empty text if the value is missing
	 */
	private String text(Object value) {
		return value == null ? "" : String.valueOf(value);
	}

}
