package com.openfinance.assistant.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;
import org.jsoup.select.NodeTraversor;
import org.jsoup.select.NodeVisitor;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Extracts the text of regulations returned as HTML by the Banco Central do Brasil website,
 * inside the JSON of its regulation search.
 *
 * <p>
 * Struck-through text is removed, because it is the revoked wording of amended provisions.
 * The page title is removed too. Each paragraph becomes one line.
 */
@Service
public class BcbHtmlTextExtractorService {

	/** Tags of struck-through text, used for revoked wording. */
	private static final String STRUCK_THROUGH = "s, strike, del";

	/** Tags whose text is not part of the regulation, such as the page title. */
	private static final String NOT_CONTENT = "title, style, script";

	/** Tags that start a new line. */
	private static final Set<String> BLOCKS = Set.of("p", "div", "td", "th", "li", "tr", "br", "table", "ul", "ol",
			"h1", "h2", "h3", "h4", "h5", "h6");

	private static final char NO_BREAK_SPACE = ' ';

	private static final char ZERO_WIDTH_SPACE = '​';

	private final JsonMapper json = JsonMapper.builder().build();

	/**
	 * Extracts the current text of a regulation.
	 *
	 * @param content JSON returned by the regulation search of the Banco Central do Brasil
	 * @return the text, one paragraph per line, without revoked wording
	 * @throws IllegalArgumentException if the content is not that JSON or has no text
	 */
	public String extract(byte[] content) {
		org.jsoup.nodes.Document html = Jsoup.parse(htmlOf(content));
		html.select(STRUCK_THROUGH).remove();
		html.select(NOT_CONTENT).remove();
		List<String> lines = new ArrayList<>();
		NodeTraversor.traverse(new LineCollector(lines), html.body());
		return String.join("\n", lines);
	}

	/**
	 * Reads the HTML of the regulation from the JSON.
	 *
	 * @param content JSON returned by the regulation search
	 * @return the HTML of the regulation
	 * @throws IllegalArgumentException if the content is not that JSON or has no text
	 */
	private String htmlOf(byte[] content) {
		String html;
		try {
			html = json.readTree(content).path("conteudo").path(0).path("Texto").asString("");
		}
		catch (JacksonException ex) {
			throw new IllegalArgumentException("Content is not a valid JSON", ex);
		}
		if (html.isBlank()) {
			throw new IllegalArgumentException("The JSON has no regulation text");
		}
		return html;
	}

	/**
	 * Joins the text of each paragraph into one line, with single spaces.
	 */
	private static final class LineCollector implements NodeVisitor {

		private final List<String> lines;

		private final StringBuilder current = new StringBuilder();

		/**
		 * Creates the collector.
		 *
		 * @param lines list that receives the lines
		 */
		private LineCollector(List<String> lines) {
			this.lines = lines;
		}

		/**
		 * Adds the text of a node, or ends the current line when a block starts.
		 *
		 * @param node visited node
		 * @param depth depth of the node
		 */
		@Override
		public void head(Node node, int depth) {
			if (node instanceof TextNode text) {
				current.append(text.getWholeText());
			}
			else if (isBlock(node)) {
				endLine();
			}
		}

		/**
		 * Ends the current line when a block ends, and at the end of the document.
		 *
		 * @param node visited node
		 * @param depth depth of the node
		 */
		@Override
		public void tail(Node node, int depth) {
			if (isBlock(node) || depth == 0) {
				endLine();
			}
		}

		/**
		 * Checks whether a node is a block that starts a new line.
		 *
		 * @param node visited node
		 * @return {@code true} for blocks such as paragraphs and table cells
		 */
		private boolean isBlock(Node node) {
			return node instanceof Element element && BLOCKS.contains(element.normalName());
		}

		/**
		 * Adds the current line to the list, unless it is blank, and starts a new one.
		 */
		private void endLine() {
			String line = normalizeSpaces(current);
			if (!line.isEmpty()) {
				lines.add(line);
			}
			current.setLength(0);
		}

		/**
		 * Replaces each sequence of spaces, including no-break spaces, by one space, removes
		 * zero-width spaces and trims the ends.
		 *
		 * @param text text to normalize
		 * @return the normalized text
		 */
		private String normalizeSpaces(CharSequence text) {
			StringBuilder result = new StringBuilder();
			boolean pendingSpace = false;
			for (int i = 0; i < text.length(); i++) {
				char character = text.charAt(i);
				if (character == ZERO_WIDTH_SPACE) {
					continue;
				}
				if (Character.isWhitespace(character) || character == NO_BREAK_SPACE) {
					pendingSpace = true;
				}
				else {
					if (pendingSpace && !result.isEmpty()) {
						result.append(' ');
					}
					result.append(character);
					pendingSpace = false;
				}
			}
			return result.toString();
		}

	}

}
