package com.openfinance.assistant.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Real regulations used in tests, published by Banco Central do Brasil. Each one has the
 * original PDF and a reference text extracted with another tool (pdftotext).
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

	/**
	 * Reads the original PDF.
	 *
	 * @return the content of the PDF file
	 */
	public byte[] pdf() {
		return read(".pdf");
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
