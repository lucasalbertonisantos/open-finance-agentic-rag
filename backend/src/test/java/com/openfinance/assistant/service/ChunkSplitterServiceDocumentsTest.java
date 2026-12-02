package com.openfinance.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import com.openfinance.assistant.model.Chunk;
import com.openfinance.assistant.service.document.ApiAccountsDocumentProcessor;
import com.openfinance.assistant.service.document.ApiConsentsDocumentProcessor;
import com.openfinance.assistant.service.document.ApiResourcesDocumentProcessor;
import com.openfinance.assistant.service.document.BcbRes32DocumentProcessor;
import com.openfinance.assistant.service.document.Circular4015DocumentProcessor;
import com.openfinance.assistant.service.document.JointRes1DocumentProcessor;
import com.openfinance.assistant.service.document.ManualApisDocumentProcessor;
import com.openfinance.assistant.service.document.ManualCustomerExperienceDocumentProcessor;
import com.openfinance.assistant.service.document.ManualScopeDocumentProcessor;
import com.openfinance.assistant.service.document.ManualSecurityDocumentProcessor;
import com.openfinance.assistant.utils.TokenCounterUtils;
import com.openfinance.assistant.utils.extractor.BcbHtmlTextExtractorUtils;
import com.openfinance.assistant.utils.extractor.OpenApiReaderUtils;
import com.openfinance.assistant.utils.extractor.PageHeaderFooterRemoverUtils;
import com.openfinance.assistant.utils.extractor.PdfTextExtractorUtils;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Applies {@link ChunkSplitterService} to the chunks of the ten covered documents, with the
 * real tokenizer of the embedding model.
 */
class ChunkSplitterServiceDocumentsTest {

	private static final int MAX_TOKENS = 400;

	private static final TokenCounterUtils COUNTER = new TokenCounterUtils(
			"models/multilingual-e5-small/tokenizer.json",
			"0b44a9d7b51c3c62626640cda0e2c2f70fdacdc25bbbd68038369d14ebdf4c39", "passage:");

	private static final ChunkSplitterService SPLITTER = new ChunkSplitterService(COUNTER, MAX_TOKENS);

	/**
	 * Releases the tokenizer after the tests.
	 */
	@AfterAll
	static void closeCounter() {
		COUNTER.close();
	}

	/**
	 * Lists each document with the chunks produced by its implementation.
	 *
	 * @return the code of each document and its chunks
	 */
	static Stream<Arguments> documents() {
		PdfTextExtractorUtils pdf = new PdfTextExtractorUtils();
		PageHeaderFooterRemoverUtils remover = new PageHeaderFooterRemoverUtils();
		ArticleChunkerService articles = new ArticleChunkerService();
		BcbHtmlTextExtractorUtils html = new BcbHtmlTextExtractorUtils();
		RevokedWordingRemoverService revoked = new RevokedWordingRemoverService();
		BcbManualChunkerService manuals = new BcbManualChunkerService();
		OpenApiChunkerService apis = new OpenApiChunkerService(new OpenApiReaderUtils());
		return Stream.of(
				chunks(new JointRes1DocumentProcessor(pdf, remover, articles), SampleDocument.JOINT_RESOLUTION_1.pdf()),
				chunks(new Circular4015DocumentProcessor(pdf, remover, articles), SampleDocument.CIRCULAR_4015.pdf()),
				chunks(new BcbRes32DocumentProcessor(html, revoked, articles), SampleDocument.BCB_RESOLUTION_32.json()),
				chunks(new ManualApisDocumentProcessor(html, revoked, manuals), SampleDocument.MANUAL_APIS.json()),
				chunks(new ManualSecurityDocumentProcessor(html, revoked, manuals), SampleDocument.MANUAL_SECURITY.json()),
				chunks(new ManualScopeDocumentProcessor(html, revoked, manuals), SampleDocument.MANUAL_SCOPE.json()),
				chunks(new ManualCustomerExperienceDocumentProcessor(html, revoked, manuals),
						SampleDocument.MANUAL_CUSTOMER_EXPERIENCE.json()),
				chunks(new ApiConsentsDocumentProcessor(apis), SampleDocument.API_CONSENTS.yaml()),
				chunks(new ApiAccountsDocumentProcessor(apis), SampleDocument.API_ACCOUNTS.yaml()),
				chunks(new ApiResourcesDocumentProcessor(apis), SampleDocument.API_RESOURCES.yaml()));
	}

	/**
	 * Checks that no embedded text, with its context line, is longer than the limit after
	 * the split.
	 *
	 * @param code code of the document
	 * @param chunks chunks produced by the implementation of the document
	 */
	@ParameterizedTest(name = "{0}")
	@MethodSource("documents")
	void fitsTheLimit(String code, List<Chunk> chunks) {
		List<Chunk> split = SPLITTER.split(chunks);

		assertThat(split).allSatisfy(chunk -> assertThat(COUNTER.count(chunk.embeddingText()))
			.as(chunk.section())
			.isLessThanOrEqualTo(MAX_TOKENS));
	}

	/**
	 * Checks that no text is lost: the words of the parts of each chunk, without the
	 * repeated first line, are the words of the chunk, in order.
	 *
	 * @param code code of the document
	 * @param chunks chunks produced by the implementation of the document
	 */
	@ParameterizedTest(name = "{0}")
	@MethodSource("documents")
	void losesNoText(String code, List<Chunk> chunks) {
		for (Chunk chunk : chunks) {
			List<Chunk> parts = SPLITTER.split(chunk);
			String header = chunk.text().lines().findFirst().orElse("");

			List<String> rebuilt = new ArrayList<>(words(parts.getFirst().text()));
			for (Chunk part : parts.subList(1, parts.size())) {
				String text = part.text();
				rebuilt.addAll(words(text.startsWith(header + "\n") ? text.substring(header.length() + 1) : text));
			}
			assertThat(rebuilt).as(chunk.section()).containsExactlyElementsOf(words(chunk.text()));
		}
	}

	/**
	 * Processes a document.
	 *
	 * @param processor implementation of the document
	 * @param content content of the downloaded file
	 * @return the code of the document and its chunks
	 */
	private static Arguments chunks(DocumentProcessor processor, byte[] content) {
		return Arguments.of(processor.code(), processor.chunk(processor.extractText(content)));
	}

	/**
	 * Splits a text into words, separated by spaces or line breaks.
	 *
	 * @param text text to split
	 * @return the words
	 */
	private static List<String> words(String text) {
		List<String> words = new ArrayList<>();
		StringBuilder current = new StringBuilder();
		for (int i = 0; i < text.length(); i++) {
			char character = text.charAt(i);
			if (Character.isWhitespace(character)) {
				addIfNotEmpty(words, current);
			}
			else {
				current.append(character);
			}
		}
		addIfNotEmpty(words, current);
		return words;
	}

	/**
	 * Adds the current word to the list, unless it is empty, and starts a new one.
	 *
	 * @param words list that receives the word
	 * @param current word being read
	 */
	private static void addIfNotEmpty(List<String> words, StringBuilder current) {
		if (!current.isEmpty()) {
			words.add(current.toString());
			current.setLength(0);
		}
	}

}
