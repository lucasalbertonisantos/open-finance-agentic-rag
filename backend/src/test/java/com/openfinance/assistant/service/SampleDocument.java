package com.openfinance.assistant.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Real regulations used in tests, published by Banco Central do Brasil. Each one has the
 * downloaded content (a PDF, or the JSON of the regulation search) and a reference text
 * extracted with another tool (pdftotext for PDFs, the HTML parser of Python for JSON).
 *
 * @param path path of the files, without the extension
 * @param articles labels of the articles, in document order
 */
public record SampleDocument(String path, List<String> articles) {

	/** Resolução Conjunta nº 1/2020, version 10, with 69 articles. */
	public static final SampleDocument JOINT_RESOLUTION_1 = new SampleDocument(
			"/documents/resolucao-conjunta-1-2020-v10",
			articles(55, Map.of(13, List.of("A"), 16, List.of("A"), 20, List.of("A"), 22,
					List.of("A", "B", "C", "D", "E"), 38, List.of("A", "B"), 48, List.of("A", "B", "C"), 52,
					List.of("A"))));

	/** Circular nº 4.015/2020, version 5, with 8 articles. */
	public static final SampleDocument CIRCULAR_4015 = new SampleDocument("/documents/circular-4015-2020-v5",
			articles(7, Map.of(6, List.of("A"))));

	/** Resolução BCB nº 32/2020, as JSON, with 28 current articles. */
	public static final SampleDocument BCB_RESOLUTION_32 = new SampleDocument("/documents/resolucao-bcb-32-2020",
			articles(18, Map.of(6, List.of("A"), 10, List.of("A"), 15, List.of("A", "B"), 16,
					List.of("A", "B", "C", "D", "E"), 17, List.of("A"))));

	/** Manual de APIs, version 7.0 (IN BCB nº 615/2025), as JSON. */
	public static final SampleDocument MANUAL_APIS = new SampleDocument("/documents/manual-apis-in-615-2025",
			List.of());

	/** Manual de Segurança, version 5.0 (IN BCB nº 720/2026), as JSON. */
	public static final SampleDocument MANUAL_SECURITY = new SampleDocument(
			"/documents/manual-seguranca-in-720-2026", List.of());

	/** Manual de Escopo de Dados e Serviços, version 8.0 (IN BCB nº 759/2026), as JSON. */
	public static final SampleDocument MANUAL_SCOPE = new SampleDocument("/documents/manual-escopo-in-759-2026",
			List.of());

	/** Manual de Experiência do Cliente, version 9.0 (IN BCB nº 760/2026), as JSON. */
	public static final SampleDocument MANUAL_CUSTOMER_EXPERIENCE = new SampleDocument(
			"/documents/manual-experiencia-cliente-in-760-2026", List.of());

	/** Consent API specification, version 3.4.0. */
	public static final SampleDocument API_CONSENTS = new SampleDocument("/documents/api-consents-3.4.0", List.of());

	/** Accounts API specification, version 2.5.1. */
	public static final SampleDocument API_ACCOUNTS = new SampleDocument("/documents/api-accounts-2.5.1", List.of());

	/** Resources API specification, version 3.1.0. */
	public static final SampleDocument API_RESOURCES = new SampleDocument("/documents/api-resources-3.1.0",
			List.of());

	/**
	 * Reads the original PDF.
	 *
	 * @return the content of the PDF file
	 */
	public byte[] pdf() {
		return read(".pdf");
	}

	/**
	 * Reads the JSON returned by the regulation search.
	 *
	 * @return the content of the JSON file
	 */
	public byte[] json() {
		return read(".json");
	}

	/**
	 * Reads the OpenAPI specification.
	 *
	 * @return the content of the YAML file
	 */
	public byte[] yaml() {
		return read(".yaml");
	}

	/**
	 * Reads the reference text.
	 *
	 * @return the text of the regulation
	 */
	public String text() {
		return new String(read(".txt"), StandardCharsets.UTF_8);
	}

	/**
	 * Lists the article labels of a regulation, such as {@code Art. 1º} and {@code Art. 22-A}.
	 *
	 * @param lastArticle number of the last article
	 * @param addedArticles letters of the articles added by amendments, after the article with
	 * the same number
	 * @return the labels, in document order
	 */
	private static List<String> articles(int lastArticle, Map<Integer, List<String>> addedArticles) {
		List<String> articles = new ArrayList<>();
		for (int number = 1; number <= lastArticle; number++) {
			String label = "Art. " + number + (number < 10 ? "º" : "");
			articles.add(label);
			for (String letter : addedArticles.getOrDefault(number, List.of())) {
				articles.add(label + "-" + letter);
			}
		}
		return articles;
	}

	/**
	 * Reads a file of the regulation.
	 *
	 * @param extension extension of the file
	 * @return the content of the file
	 */
	private byte[] read(String extension) {
		try (InputStream file = SampleDocument.class.getResourceAsStream(path + extension)) {
			return file.readAllBytes();
		}
		catch (IOException ex) {
			throw new IllegalStateException(ex);
		}
	}

}
