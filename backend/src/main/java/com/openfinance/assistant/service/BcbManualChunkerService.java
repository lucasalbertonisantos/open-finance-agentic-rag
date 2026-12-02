package com.openfinance.assistant.service;

import java.util.ArrayList;
import java.util.List;

import com.openfinance.assistant.model.Chunk;
import org.springframework.stereotype.Service;

/**
 * Splits an Open Finance manual published by Banco Central do Brasil into chunks.
 *
 * <p>
 * A manual is published inside a normative instruction, with this layout:
 * <ol>
 * <li>the normative instruction, before the line that starts with {@code ANEXO};</li>
 * <li>the annex: title, change history and references;</li>
 * <li>the body, with numbered sections ({@code 3. Proteção}) and items ({@code 3.17 ...});</li>
 * <li>the technical note that justifies the publication, from {@code NOTA nnn/aaaa}.</li>
 * </ol>
 * Each item becomes a chunk with the title of its section as the first line. A section
 * becomes a chunk only when it has text before its first item.
 */
@Service
public class BcbManualChunkerService {

	static final String NORMATIVE_INSTRUCTION = "Normative instruction";

	static final String ANNEX = "Annex";

	static final String TECHNICAL_NOTE = "Technical note";

	private static final String ANNEX_START = "ANEXO";

	private static final String NOTE_START = "NOTA ";

	private static final String NOTE_DATE_START = "Brasília,";

	/** Longest section title; longer lines are paragraphs. */
	private static final int MAX_HEADING_LENGTH = 200;

	/**
	 * Splits the text of a manual into chunks.
	 *
	 * @param document name of the manual, kept in every chunk for citation
	 * @param text text of the normative instruction that publishes the manual
	 * @return the chunks in document order
	 * @throws IllegalArgumentException if the text does not have the expected layout, which
	 * means the publication changed and needs review
	 */
	public List<Chunk> chunk(String document, String text) {
		List<String> lines = text.lines().filter(line -> !line.isBlank()).toList();
		int annexStart = annexStart(lines);
		int noteStart = noteStart(lines);
		if (annexStart < 0 || noteStart < 0 || noteStart < annexStart) {
			throw new IllegalArgumentException("The manual does not have the expected layout: " + document);
		}
		List<Chunk> chunks = new ArrayList<>();
		addChunk(chunks, document, NORMATIVE_INSTRUCTION, lines.subList(0, annexStart));
		chunks.addAll(bodyChunks(document, lines.subList(annexStart, noteStart)));
		addChunk(chunks, document, TECHNICAL_NOTE, lines.subList(noteStart, lines.size()));
		return chunks;
	}

	/**
	 * Splits the annex and the body of the manual into the annex chunk, section chunks and
	 * item chunks.
	 *
	 * @param document name of the manual
	 * @param lines lines from the annex to the end of the body
	 * @return the chunks in document order
	 */
	private List<Chunk> bodyChunks(String document, List<String> lines) {
		List<Chunk> chunks = new ArrayList<>();
		String label = ANNEX;
		List<String> current = new ArrayList<>();
		String heading = null;
		int section = 0;
		for (String line : lines) {
			if (isSectionHeading(line, section + 1)) {
				addChunk(chunks, document, label, current, heading);
				section++;
				heading = line;
				label = String.valueOf(section);
				current = new ArrayList<>(List.of(line));
			}
			else if (section > 0 && isItem(line, section)) {
				addChunk(chunks, document, label, current, heading);
				label = itemNumber(line);
				current = new ArrayList<>(List.of(heading, line));
			}
			else {
				current.add(line);
			}
		}
		addChunk(chunks, document, label, current, heading);
		return chunks;
	}

	/**
	 * Checks whether a line is the title of the expected section, such as
	 * {@code 3. Proteção}. Numbered list entries, such as {@code 1. não, 2. sim.} or
	 * {@code 5. o prazo do consentimento;}, are not titles.
	 *
	 * @param line line of the manual
	 * @param expected number of the next section
	 * @return {@code true} if the line starts the expected section
	 */
	private boolean isSectionHeading(String line, int expected) {
		String prefix = expected + ". ";
		return line.startsWith(prefix) && line.length() > prefix.length() && line.length() <= MAX_HEADING_LENGTH
				&& Character.isUpperCase(line.charAt(prefix.length())) && !line.contains(";");
	}

	/**
	 * Checks whether a line starts an item of the current section, such as {@code 3.17 ...}
	 * or {@code 4.1.3.1 ...}.
	 *
	 * @param line line of the manual
	 * @param section number of the current section
	 * @return {@code true} if the line starts an item
	 */
	private boolean isItem(String line, int section) {
		String[] words = line.split(" ", 2);
		if (words.length < 2) {
			return false;
		}
		List<String> numbers = splitOnDots(removeTrailingDot(words[0]));
		return numbers.size() >= 2 && numbers.get(0).equals(String.valueOf(section)) && allDigits(numbers);
	}

	/**
	 * Returns the number of an item, such as {@code 3.17}.
	 *
	 * @param line line that starts an item
	 * @return the item number, without a trailing dot
	 */
	private String itemNumber(String line) {
		return removeTrailingDot(line.split(" ", 2)[0]);
	}

	/**
	 * Splits a text on each dot, such as {@code 4.1.3} into {@code 4}, {@code 1} and {@code 3}.
	 *
	 * @param text text to split
	 * @return the parts, including empty ones
	 */
	private List<String> splitOnDots(String text) {
		List<String> parts = new ArrayList<>();
		int start = 0;
		int dot = text.indexOf('.');
		while (dot >= 0) {
			parts.add(text.substring(start, dot));
			start = dot + 1;
			dot = text.indexOf('.', start);
		}
		parts.add(text.substring(start));
		return parts;
	}

	/**
	 * Checks whether every part is a non-empty sequence of digits.
	 *
	 * @param parts parts of an item number
	 * @return {@code true} if all parts are numbers
	 */
	private boolean allDigits(List<String> parts) {
		for (String part : parts) {
			if (part.isEmpty() || !part.chars().allMatch(Character::isDigit)) {
				return false;
			}
		}
		return true;
	}

	/**
	 * Removes the dot at the end of a text, if there is one.
	 *
	 * @param text text such as {@code 3.17.}
	 * @return the text without the trailing dot
	 */
	private String removeTrailingDot(String text) {
		return text.endsWith(".") ? text.substring(0, text.length() - 1) : text;
	}

	/**
	 * Finds where the annex starts.
	 *
	 * @param lines lines of the text
	 * @return the index of the first line of the annex, or -1 if there is none
	 */
	private int annexStart(List<String> lines) {
		for (int i = 0; i < lines.size(); i++) {
			if (lines.get(i).startsWith(ANNEX_START)) {
				return i;
			}
		}
		return -1;
	}

	/**
	 * Finds where the technical note starts, including the date line before it.
	 *
	 * @param lines lines of the text
	 * @return the index of the first line of the note, or -1 if there is none
	 */
	private int noteStart(List<String> lines) {
		for (int i = 0; i < lines.size(); i++) {
			String line = lines.get(i);
			if (line.startsWith(NOTE_START) && line.length() > NOTE_START.length()
					&& Character.isDigit(line.charAt(NOTE_START.length()))) {
				return i > 0 && lines.get(i - 1).startsWith(NOTE_DATE_START) ? i - 1 : i;
			}
		}
		return -1;
	}

	/**
	 * Adds a chunk, unless it is empty or has only the title of its section, which is
	 * repeated in each of its items.
	 *
	 * @param chunks list that receives the chunk
	 * @param document name of the manual
	 * @param label label of the chunk
	 * @param lines lines of the chunk
	 * @param heading title of the current section, or {@code null}
	 */
	private void addChunk(List<Chunk> chunks, String document, String label, List<String> lines, String heading) {
		if (!(lines.size() == 1 && lines.get(0).equals(heading))) {
			addChunk(chunks, document, label, lines);
		}
	}

	/**
	 * Adds a chunk, unless it is empty.
	 *
	 * @param chunks list that receives the chunk
	 * @param document name of the manual
	 * @param label label of the chunk
	 * @param lines lines of the chunk
	 */
	private void addChunk(List<Chunk> chunks, String document, String label, List<String> lines) {
		if (!lines.isEmpty()) {
			chunks.add(new Chunk(document, label, String.join("\n", lines)));
		}
	}

}
