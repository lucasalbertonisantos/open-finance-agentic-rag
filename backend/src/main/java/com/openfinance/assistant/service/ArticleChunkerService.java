package com.openfinance.assistant.service;

import java.util.ArrayList;
import java.util.List;

import com.openfinance.assistant.model.Chunk;
import org.springframework.stereotype.Service;

/**
 * Splits a Brazilian regulation into one chunk per article.
 *
 * <p>
 * An article starts on a line such as {@code Art. 1º Text}. The following lines belong to
 * it until another article starts. Text before the first article becomes the preamble.
 */
@Service
public class ArticleChunkerService {

	private static final String PREAMBLE = "Preamble";

	private static final String ARTICLE_PREFIX = "Art. ";

	/**
	 * Splits the text of a document into chunks, skipping sections without content.
	 *
	 * @param document name of the document, kept in every chunk for citation
	 * @param text full text of the document
	 * @return the chunks in document order, or an empty list if the text is blank
	 */
	public List<Chunk> chunk(String document, String text) {
		List<Chunk> chunks = new ArrayList<>();
		String section = PREAMBLE;
		StringBuilder content = new StringBuilder();
		for (String line : text.lines().toList()) {
			if (startsArticle(line)) {
				addChunk(chunks, document, section, content.toString());
				section = articleLabel(line);
				content = new StringBuilder(textAfterLabel(line));
			}
			else {
				content.append('\n').append(line);
			}
		}
		addChunk(chunks, document, section, content.toString());
		return chunks;
	}

	/**
	 * Checks whether a line starts an article: the prefix {@code "Art. "} followed by a digit.
	 *
	 * @param line line of the document
	 * @return {@code true} if the line starts an article
	 */
	private boolean startsArticle(String line) {
		String stripped = line.strip();
		return stripped.startsWith(ARTICLE_PREFIX) && Character.isDigit(stripped.charAt(ARTICLE_PREFIX.length()));
	}

	/**
	 * Extracts the article label, such as {@code Art. 10} from
	 * {@code Art. 10. The customer must...}
	 *
	 * @param line line that starts an article
	 * @return the label, without the dot after the number
	 */
	private String articleLabel(String line) {
		String number = splitArticleLine(line)[1];
		return ARTICLE_PREFIX + removeTrailingDot(number);
	}

	/**
	 * Extracts the text after the article label, such as {@code The customer must...} from
	 * {@code Art. 10. The customer must...}
	 *
	 * @param line line that starts an article
	 * @return the text, or an empty string if the line has only the label
	 */
	private String textAfterLabel(String line) {
		String[] parts = splitArticleLine(line);
		return parts.length > 2 ? parts[2] : "";
	}

	/**
	 * Splits an article line into prefix, number and text. For example,
	 * {@code Art. 10. The customer must...} becomes {@code Art.}, {@code 10.} and
	 * {@code The customer must...}
	 *
	 * @param line line that starts an article
	 * @return two parts, or three if there is text after the number
	 */
	private String[] splitArticleLine(String line) {
		return line.strip().split(" ", 3);
	}

	/**
	 * Removes the dot at the end of an article number, such as {@code 10.}
	 *
	 * @param number article number
	 * @return the number without the trailing dot
	 */
	private String removeTrailingDot(String number) {
		return number.endsWith(".") ? number.substring(0, number.length() - 1) : number;
	}

	/**
	 * Adds a chunk to the list, unless its text is blank.
	 *
	 * @param chunks list that receives the chunk
	 * @param document name of the document
	 * @param section label of the article, or the preamble
	 * @param text content of the section
	 */
	private void addChunk(List<Chunk> chunks, String document, String section, String text) {
		if (!text.isBlank()) {
			chunks.add(new Chunk(document, section, text.strip()));
		}
	}

}
