package com.openfinance.assistant.service;

import java.util.ArrayList;
import java.util.List;

import com.openfinance.assistant.model.Chunk;
import com.openfinance.assistant.utils.TokenCounterUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Splits chunks that are longer than the token limit, so that each one fits the embedding
 * model and stays focused on one subject.
 *
 * <p>
 * Chunks are cut between lines (paragraphs, items, list entries), never inside a sentence
 * when it can be avoided. A line that alone is too long is cut between sentences, and a
 * sentence that alone is too long is cut between words. The first line of the chunk, which
 * gives its context (a section title, an operation or the main rule of an article), is
 * repeated at the start of each part, unless it is too long. Each part is labeled, such as
 * {@code Art. 38 (part 2 of 4)}.
 *
 * <p>
 * The limit applies to the whole text given to the embedding model, with the document and
 * the label on its first line (see {@link Chunk#embeddingText()}).
 */
@Service
public class ChunkSplitterService {

	/** Longest label suffix of a part, reserved when counting the tokens of each part. */
	private static final String LONGEST_PART_SUFFIX = " (part 999 of 999)";

	private final TokenCounterUtils counter;

	private final int maxTokens;

	/**
	 * Creates the service.
	 *
	 * @param counter counter of tokens of the embedding model
	 * @param maxTokens largest number of tokens of a chunk, including the passage prefix
	 */
	public ChunkSplitterService(TokenCounterUtils counter, @Value("${openfinance.chunk.max-tokens}") int maxTokens) {
		this.counter = counter;
		this.maxTokens = maxTokens;
	}

	/**
	 * Splits every chunk that is longer than the limit, keeping the order.
	 *
	 * @param chunks chunks of a document
	 * @return the chunks, with the long ones replaced by their parts
	 */
	public List<Chunk> split(List<Chunk> chunks) {
		List<Chunk> result = new ArrayList<>();
		for (Chunk chunk : chunks) {
			result.addAll(split(chunk));
		}
		return result;
	}

	/**
	 * Splits a chunk that is longer than the limit.
	 *
	 * @param chunk chunk to split
	 * @return the chunk itself if it fits, or its parts
	 */
	public List<Chunk> split(Chunk chunk) {
		if (counter.count(chunk.embeddingText()) <= maxTokens) {
			return List.of(chunk);
		}
		String context = Chunk.context(chunk.document(), chunk.section() + LONGEST_PART_SUFFIX);
		List<String> lines = chunk.text().lines().toList();
		String header = lines.getFirst();
		String repeated = counter.count(Chunk.embeddingText(context, header)) <= maxTokens / 2 ? header : null;
		List<Unit> units = new ArrayList<>();
		for (String line : lines) {
			units.addAll(unitsOf(line, repeated, context));
		}
		List<String> parts = pack(units, repeated, context);
		List<Chunk> result = new ArrayList<>();
		for (int i = 0; i < parts.size(); i++) {
			String label = chunk.section() + " (part " + (i + 1) + " of " + parts.size() + ")";
			result.add(new Chunk(chunk.document(), label, parts.get(i)));
		}
		return result;
	}

	/**
	 * Turns a line into units that fit a part on their own: the line itself, or its
	 * sentences, or groups of words.
	 *
	 * @param line line of the chunk
	 * @param repeated first line repeated in each part, or {@code null}
	 * @param context first line of the embedded text of a part
	 * @return the units, the first one starting a new line
	 */
	private List<Unit> unitsOf(String line, String repeated, String context) {
		if (fits(context, repeated, line)) {
			return List.of(new Unit(line, true));
		}
		List<Unit> units = new ArrayList<>();
		for (String sentence : sentences(line)) {
			if (fits(context, repeated, sentence)) {
				units.add(new Unit(sentence, false));
			}
			else {
				for (String group : wordGroups(sentence, repeated, context)) {
					units.add(new Unit(group, false));
				}
			}
		}
		units.set(0, units.getFirst().startingLine());
		return units;
	}

	/**
	 * Groups units into parts, adding units to a part while it fits the limit.
	 *
	 * @param units units of the chunk, in order
	 * @param repeated first line repeated at the start of each part after the first, or
	 * {@code null}
	 * @param context first line of the embedded text of a part
	 * @return the text of each part
	 */
	private List<String> pack(List<Unit> units, String repeated, String context) {
		List<String> parts = new ArrayList<>();
		StringBuilder current = new StringBuilder();
		for (Unit unit : units) {
			String candidate = current.isEmpty() ? unit.text()
					: current + (unit.startsLine() ? "\n" : " ") + unit.text();
			String prefix = prefixFor(parts, repeated);
			if (current.isEmpty() || fits(context, prefix, candidate)) {
				current.setLength(0);
				current.append(candidate);
			}
			else {
				parts.add(withPrefix(prefix, current.toString()));
				current.setLength(0);
				current.append(unit.text());
			}
		}
		parts.add(withPrefix(prefixFor(parts, repeated), current.toString()));
		return parts;
	}

	/**
	 * Returns the line repeated at the start of the next part: none for the first part,
	 * which already starts with it.
	 *
	 * @param parts parts already completed
	 * @param repeated first line of the chunk, or {@code null} if it is not repeated
	 * @return the line to repeat, or {@code null}
	 */
	private String prefixFor(List<String> parts, String repeated) {
		return parts.isEmpty() ? null : repeated;
	}

	/**
	 * Checks whether the embedded text of a part fits the limit: the context line, the
	 * repeated first line and the text.
	 *
	 * @param context first line of the embedded text of a part
	 * @param prefix first line repeated before the text, or {@code null}
	 * @param text text of the part
	 * @return {@code true} if the part has at most the maximum number of tokens
	 */
	private boolean fits(String context, String prefix, String text) {
		return counter.count(Chunk.embeddingText(context, withPrefix(prefix, text))) <= maxTokens;
	}

	/**
	 * Adds the repeated first line before a text.
	 *
	 * @param prefix first line repeated before the text, or {@code null}
	 * @param text text of the part
	 * @return the text, after the prefix line if there is one
	 */
	private String withPrefix(String prefix, String text) {
		return prefix == null ? text : prefix + "\n" + text;
	}

	/**
	 * Splits a line into sentences, after each period followed by a space.
	 *
	 * @param line line to split
	 * @return the sentences, each with its period
	 */
	private List<String> sentences(String line) {
		List<String> sentences = new ArrayList<>();
		int start = 0;
		int end = line.indexOf(". ");
		while (end >= 0) {
			sentences.add(line.substring(start, end + 1));
			start = end + 2;
			end = line.indexOf(". ", start);
		}
		sentences.add(line.substring(start));
		return sentences;
	}

	/**
	 * Groups the words of a sentence that is too long, adding words to a group while it fits
	 * the limit. A single word longer than the limit becomes a group of its own.
	 *
	 * @param sentence sentence to split
	 * @param repeated first line repeated in each part, or {@code null}
	 * @param context first line of the embedded text of a part
	 * @return the groups of words
	 */
	private List<String> wordGroups(String sentence, String repeated, String context) {
		List<String> groups = new ArrayList<>();
		StringBuilder current = new StringBuilder();
		for (String word : words(sentence)) {
			String candidate = current.isEmpty() ? word : current + " " + word;
			if (current.isEmpty() || fits(context, repeated, candidate)) {
				current.setLength(0);
				current.append(candidate);
			}
			else {
				groups.add(current.toString());
				current.setLength(0);
				current.append(word);
			}
		}
		groups.add(current.toString());
		return groups;
	}

	/**
	 * Splits a text on each space.
	 *
	 * @param text text to split
	 * @return the words, without empty ones
	 */
	private List<String> words(String text) {
		List<String> words = new ArrayList<>();
		int start = 0;
		int space = text.indexOf(' ');
		while (space >= 0) {
			addIfNotEmpty(words, text.substring(start, space));
			start = space + 1;
			space = text.indexOf(' ', start);
		}
		addIfNotEmpty(words, text.substring(start));
		return words;
	}

	/**
	 * Adds a word to the list, unless it is empty.
	 *
	 * @param words list that receives the word
	 * @param word word to add
	 */
	private void addIfNotEmpty(List<String> words, String word) {
		if (!word.isEmpty()) {
			words.add(word);
		}
	}

	/**
	 * A piece of a chunk that is never split further.
	 *
	 * @param text text of the piece
	 * @param startsLine whether the piece starts a new line of the chunk
	 */
	private record Unit(String text, boolean startsLine) {

		/**
		 * Returns this unit marked as the start of a line.
		 *
		 * @return the unit starting a line
		 */
		private Unit startingLine() {
			return new Unit(text, true);
		}

	}

}
