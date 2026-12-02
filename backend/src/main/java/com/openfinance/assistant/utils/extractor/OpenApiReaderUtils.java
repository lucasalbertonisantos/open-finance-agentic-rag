package com.openfinance.assistant.utils.extractor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.YAMLException;

/**
 * Reads OpenAPI specifications written in YAML and resolves their internal references
 * ({@code $ref}), such as {@code #/components/schemas/CreateConsent}.
 */
@Component
public class OpenApiReaderUtils {

	private static final String REF = "$ref";

	private static final String LOCAL_REFERENCE = "#/";

	/** Longest chain of references followed, to stop on circular references. */
	private static final int MAX_REFERENCE_CHAIN = 20;

	/**
	 * Reads a specification. Only plain YAML is accepted: tags that create Java objects are
	 * rejected.
	 *
	 * @param yaml content of the specification
	 * @return the specification as nested maps and lists
	 * @throws IllegalArgumentException if the content is not a YAML document with keys
	 */
	@SuppressWarnings("unchecked")
	public Map<String, Object> read(String yaml) {
		Object root;
		try {
			root = new Yaml(new SafeConstructor(new LoaderOptions())).load(yaml);
		}
		catch (YAMLException ex) {
			throw new IllegalArgumentException("Content is not a valid YAML", ex);
		}
		if (!(root instanceof Map)) {
			throw new IllegalArgumentException("Content is not an OpenAPI specification");
		}
		return (Map<String, Object>) root;
	}

	/**
	 * Follows the references of a node until a node without reference is found.
	 *
	 * @param root whole specification
	 * @param node node that may be a reference
	 * @return the referenced node, or the node itself; an empty map if it is not a map
	 * @throws IllegalArgumentException if a reference is not internal, does not exist or is
	 * circular
	 */
	public Map<String, Object> resolve(Map<String, Object> root, Object node) {
		Map<String, Object> current = asMap(node);
		int followed = 0;
		while (current.get(REF) instanceof String reference) {
			if (++followed > MAX_REFERENCE_CHAIN) {
				throw new IllegalArgumentException("Circular reference: " + reference);
			}
			current = asMap(find(root, reference));
		}
		return current;
	}

	/**
	 * Returns the name of the component a node refers to, such as {@code CreateConsent}.
	 *
	 * @param node node that may be a reference
	 * @return the last part of the reference, or {@code null} if the node is not a reference
	 */
	public String referenceName(Object node) {
		if (asMap(node).get(REF) instanceof String reference) {
			return reference.substring(reference.lastIndexOf('/') + 1);
		}
		return null;
	}

	/**
	 * Converts a node to a map.
	 *
	 * @param node node of the specification
	 * @return the node as a map, or an empty map if it is not one
	 */
	@SuppressWarnings("unchecked")
	public Map<String, Object> asMap(Object node) {
		return node instanceof Map ? (Map<String, Object>) node : Map.of();
	}

	/**
	 * Converts a node to a list.
	 *
	 * @param node node of the specification
	 * @return the node as a list, or an empty list if it is not one
	 */
	@SuppressWarnings("unchecked")
	public List<Object> asList(Object node) {
		return node instanceof List ? (List<Object>) node : List.of();
	}

	/**
	 * Finds the node a reference points to.
	 *
	 * @param root whole specification
	 * @param reference reference such as {@code #/components/schemas/CreateConsent}
	 * @return the referenced node
	 * @throws IllegalArgumentException if the reference is not internal or does not exist
	 */
	private Object find(Map<String, Object> root, String reference) {
		if (!reference.startsWith(LOCAL_REFERENCE)) {
			throw new IllegalArgumentException("Only internal references are supported: " + reference);
		}
		Object node = root;
		for (String key : splitPath(reference.substring(LOCAL_REFERENCE.length()))) {
			node = asMap(node).get(key);
			if (node == null) {
				throw new IllegalArgumentException("Reference not found: " + reference);
			}
		}
		return node;
	}

	/**
	 * Splits a reference path on each slash and decodes the escaped characters of JSON
	 * Pointer ({@code ~1} for a slash and {@code ~0} for a tilde).
	 *
	 * @param path path such as {@code components/schemas/CreateConsent}
	 * @return the keys of the path
	 */
	private List<String> splitPath(String path) {
		List<String> keys = new ArrayList<>();
		int start = 0;
		int slash = path.indexOf('/');
		while (slash >= 0) {
			keys.add(decode(path.substring(start, slash)));
			start = slash + 1;
			slash = path.indexOf('/', start);
		}
		keys.add(decode(path.substring(start)));
		return keys;
	}

	/**
	 * Decodes the escaped characters of a JSON Pointer key.
	 *
	 * @param key key of a reference path
	 * @return the decoded key
	 */
	private String decode(String key) {
		return key.replace("~1", "/").replace("~0", "~");
	}

}
