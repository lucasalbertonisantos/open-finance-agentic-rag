package com.openfinance.assistant.utils;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;

import ai.djl.huggingface.tokenizers.Encoding;
import ai.djl.huggingface.tokenizers.HuggingFaceTokenizer;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * Counts tokens the same way as the embedding model, with its own tokenizer, and gives the
 * tokens to the model.
 *
 * <p>
 * The tokenizer file is part of the project. Its SHA-256 is checked when it is loaded, so a
 * changed or corrupted file stops the application instead of producing wrong counts.
 */
@Component
public class TokenCounterUtils {

	/** Keeps every token: counting must not stop at the model limit. */
	private static final Map<String, String> OPTIONS = Map.of("addSpecialTokens", "true", "truncation", "false",
			"padding", "false");

	private final HuggingFaceTokenizer tokenizer;

	private final String passagePrefix;

	/**
	 * Loads the tokenizer from the classpath and checks its hash.
	 *
	 * @param resource classpath location of the {@code tokenizer.json} file
	 * @param expectedSha256 SHA-256 the file must have
	 * @param passagePrefix prefix the model expects before passages, such as {@code passage:}
	 * @throws IllegalStateException if the file is missing or its hash differs
	 */
	public TokenCounterUtils(@Value("${openfinance.embedding.tokenizer}") String resource,
			@Value("${openfinance.embedding.tokenizer-sha256}") String expectedSha256,
			@Value("${openfinance.embedding.passage-prefix}") String passagePrefix) {
		byte[] content = read(resource);
		String actualSha256 = sha256(content);
		if (!actualSha256.equals(expectedSha256)) {
			throw new IllegalStateException("Unexpected tokenizer " + resource + ": SHA-256 " + actualSha256);
		}
		this.passagePrefix = passagePrefix;
		this.tokenizer = load(content);
	}

	/**
	 * Counts the tokens of a passage as the model will receive it: with the passage prefix
	 * and the special tokens that mark its start and end.
	 *
	 * @param text text of the passage
	 * @return the number of tokens
	 */
	public int count(String text) {
		return encode(passagePrefix + " " + text).getIds().length;
	}

	/**
	 * Converts a text into tokens, with the special tokens that mark its start and end. The
	 * caller adds the prefix the model expects, such as {@code passage:} or {@code query:}.
	 *
	 * @param text text to convert, with its prefix
	 * @return the token ids, the attention mask and the type ids the model receives
	 */
	public Encoding encode(String text) {
		return tokenizer.encode(text);
	}

	/**
	 * Releases the native resources of the tokenizer.
	 */
	@PreDestroy
	public void close() {
		tokenizer.close();
	}

	/**
	 * Reads a classpath resource.
	 *
	 * @param resource classpath location
	 * @return the content of the resource
	 * @throws IllegalStateException if the resource does not exist
	 */
	private byte[] read(String resource) {
		try (InputStream input = new ClassPathResource(resource).getInputStream()) {
			return input.readAllBytes();
		}
		catch (IOException ex) {
			throw new IllegalStateException("Tokenizer not found: " + resource, ex);
		}
	}

	/**
	 * Creates the tokenizer from the content of its file.
	 *
	 * @param content content of {@code tokenizer.json}
	 * @return the tokenizer
	 */
	private HuggingFaceTokenizer load(byte[] content) {
		try {
			return HuggingFaceTokenizer.newInstance(new ByteArrayInputStream(content), OPTIONS);
		}
		catch (IOException ex) {
			throw new UncheckedIOException("Could not load the tokenizer", ex);
		}
	}

	/**
	 * Calculates the SHA-256 hash of a content.
	 *
	 * @param content content to hash
	 * @return the hash in 64 hexadecimal characters
	 */
	private String sha256(byte[] content) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
		}
		catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("SHA-256 is not available", ex);
		}
	}

}
