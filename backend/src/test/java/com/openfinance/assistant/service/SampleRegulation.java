package com.openfinance.assistant.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Real regulation used in tests: Resolução Conjunta nº 1/2020, version 10, published by
 * Banco Central do Brasil.
 */
public final class SampleRegulation {

	private static final String PATH = "/documents/resolucao-conjunta-1-2020-v10";

	// Articles added by amendments, after the article with the same number
	private static final Map<Integer, List<String>> ADDED_ARTICLES = Map.of(13, List.of("A"), 16, List.of("A"), 20,
			List.of("A"), 22, List.of("A", "B", "C", "D", "E"), 38, List.of("A", "B"), 48, List.of("A", "B", "C"), 52,
			List.of("A"));

	private static final int LAST_ARTICLE = 55;

	private SampleRegulation() {
	}

	/**
	 * Reads the original PDF.
	 *
	 * @return the content of the PDF file
	 */
	public static byte[] pdf() {
		return read(".pdf");
	}

	/**
	 * Reads the reference text, extracted from the PDF with another tool (pdftotext).
	 *
	 * @return the text of the regulation
	 */
	public static String text() {
		return new String(read(".txt"), StandardCharsets.UTF_8);
	}

	/**
	 * Lists the labels of the 69 articles, in document order.
	 *
	 * @return the labels, such as {@code Art. 1º} and {@code Art. 22-A}
	 */
	public static List<String> articles() {
		List<String> articles = new ArrayList<>();
		for (int number = 1; number <= LAST_ARTICLE; number++) {
			articles.add("Art. " + number + (number < 10 ? "º" : ""));
			for (String letter : ADDED_ARTICLES.getOrDefault(number, List.of())) {
				articles.add("Art. " + number + "-" + letter);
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
	private static byte[] read(String extension) {
		try (InputStream file = SampleRegulation.class.getResourceAsStream(PATH + extension)) {
			return file.readAllBytes();
		}
		catch (IOException ex) {
			throw new IllegalStateException(ex);
		}
	}

}
