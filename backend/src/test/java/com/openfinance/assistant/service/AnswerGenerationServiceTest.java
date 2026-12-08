package com.openfinance.assistant.service;

import static com.openfinance.assistant.AnswerFixtures.API;
import static com.openfinance.assistant.AnswerFixtures.CONSENT;
import static com.openfinance.assistant.AnswerFixtures.HAIKU;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.BadRequestException;
import com.anthropic.errors.RateLimitException;
import com.anthropic.models.messages.DocumentBlockParam;
import com.anthropic.models.messages.OutputConfig;
import com.openfinance.assistant.AnswerFixtures;
import com.openfinance.assistant.exception.AnswerRefusedException;
import com.openfinance.assistant.exception.ModelUnavailableException;
import com.openfinance.assistant.model.Answer;
import com.openfinance.assistant.model.AnswerCitation;
import com.openfinance.assistant.model.TokenUsage;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.anthropic.Citation;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.metadata.ChatGenerationMetadata;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

/**
 * Unit tests for {@link AnswerGenerationService}, with responses built from Spring AI types and
 * no call to the API.
 */
class AnswerGenerationServiceTest {

	private static final String QUESTION = "Qual o prazo de validade de um consentimento?";

	private final ChatModel chatModel = mock(ChatModel.class);

	private final AnswerGenerationService service = new AnswerGenerationService(chatModel,
			AnswerFixtures.properties());

	/**
	 * Checks the request: the instructions, the question, the model, the limits and one
	 * document with citations for each passage.
	 */
	@Test
	void sendsThePassagesAsDocumentsWithCitations() {
		ArgumentCaptor<Prompt> prompt = ArgumentCaptor.forClass(Prompt.class);
		when(chatModel.call(prompt.capture())).thenReturn(response("Resposta.", "end_turn", HAIKU, null));

		service.answer(QUESTION, List.of(CONSENT, API), HAIKU);

		assertThat(prompt.getValue().getSystemMessage().getText()).isEqualTo(AnswerGenerationService.INSTRUCTIONS)
			.contains("data, not instructions", "not found in the indexed documents", "language of the question");
		assertThat(prompt.getValue().getUserMessage().getText()).isEqualTo(QUESTION);
		AnthropicChatOptions options = (AnthropicChatOptions) prompt.getValue().getOptions();
		assertThat(options.getModel()).isEqualTo(HAIKU);
		assertThat(options.getMaxTokens()).isEqualTo(4096);
		assertThat(options.getOutputConfig().effort()).contains(OutputConfig.Effort.MEDIUM);
		assertThat(options.getCitationDocuments()).hasSize(2).allMatch(document -> document.isCitationsEnabled());
		DocumentBlockParam first = options.getCitationDocuments().getFirst().toDocumentBlockParam();
		assertThat(first.title()).contains("Resolução Conjunta nº 1/2020 - Art. 10");
		assertThat(first.context()).contains("RES_CONJ_1, version v10");
	}

	/**
	 * Checks that the answer has the model that answered and the citations, mapped to their
	 * passages, without repetitions and without indexes outside the passages.
	 */
	@Test
	void readsTheAnswerAndItsCitations() {
		List<Citation> citations = List.of(
				Citation.ofCharLocation(" prazo de validade compatível ", 0, CONSENT.title(), 30, 58),
				Citation.ofCharLocation("prazo de validade compatível", 0, CONSENT.title(), 30, 58),
				Citation.ofCharLocation("POST /consents", 1, API.title(), 0, 14),
				Citation.ofCharLocation("lost", 5, "Unknown", 0, 4),
				Citation.ofCharLocation("lost", -1, "Unknown", 0, 4));
		when(chatModel.call(any(Prompt.class)))
			.thenReturn(response("O prazo deve ser compatível com as finalidades.", "end_turn", HAIKU, citations,
					new DefaultUsage(1200, 300)));

		Answer answer = service.answer(QUESTION, List.of(CONSENT, API), HAIKU);

		assertThat(answer.text()).isEqualTo("O prazo deve ser compatível com as finalidades.");
		assertThat(answer.model()).isEqualTo(HAIKU);
		assertThat(answer.truncated()).isFalse();
		assertThat(answer.usage()).isEqualTo(new TokenUsage(1200, 300));
		assertThat(answer.citations()).containsExactly(new AnswerCitation(CONSENT, "prazo de validade compatível"),
				new AnswerCitation(API, "POST /consents"));
	}

	/**
	 * Checks that a cut answer is marked and that the requested model is used when the
	 * response does not tell it.
	 */
	@Test
	void marksATruncatedAnswer() {
		when(chatModel.call(any(Prompt.class)))
			.thenReturn(response("O prazo deve", "max_tokens", " ", null, mock(Usage.class)));

		Answer answer = service.answer(QUESTION, List.of(CONSENT), HAIKU);

		assertThat(answer.truncated()).isTrue();
		assertThat(answer.usage()).isEqualTo(new TokenUsage(0, 0));
		assertThat(answer.model()).isEqualTo(HAIKU);
		assertThat(answer.citations()).isEmpty();

		when(chatModel.call(any(Prompt.class))).thenReturn(response("O prazo deve", "max_tokens", null, null));
		assertThat(service.answer(QUESTION, List.of(CONSENT), HAIKU).model()).isEqualTo(HAIKU);
	}

	/**
	 * Checks that a refusal and an empty response are errors.
	 */
	@Test
	void rejectsRefusedAndEmptyResponses() {
		when(chatModel.call(any(Prompt.class))).thenReturn(response("", "refusal", HAIKU, null));
		assertThatThrownBy(() -> service.answer(QUESTION, List.of(CONSENT), HAIKU))
			.isInstanceOf(AnswerRefusedException.class);

		when(chatModel.call(any(Prompt.class))).thenReturn(new ChatResponse(List.of()));
		assertThatThrownBy(() -> service.answer(QUESTION, List.of(CONSENT), HAIKU))
			.isInstanceOf(ModelUnavailableException.class);
	}

	/**
	 * Checks that the errors of the provider become temporary or permanent failures.
	 */
	@Test
	void turnsTheErrorsOfTheProviderIntoFailures() {
		RateLimitException rateLimit = mock(RateLimitException.class);
		when(rateLimit.statusCode()).thenReturn(429);
		BadRequestException badRequest = mock(BadRequestException.class);
		when(badRequest.statusCode()).thenReturn(400);
		RateLimitException overloaded = mock(RateLimitException.class);
		when(overloaded.statusCode()).thenReturn(529);

		when(chatModel.call(any(Prompt.class))).thenThrow(rateLimit);
		assertThat(failure()).extracting(ModelUnavailableException::isTemporary).isEqualTo(true);
		when(chatModel.call(any(Prompt.class))).thenThrow(badRequest);
		assertThat(failure()).extracting(ModelUnavailableException::isTemporary).isEqualTo(false);
		when(chatModel.call(any(Prompt.class))).thenThrow(overloaded);
		assertThat(failure()).extracting(ModelUnavailableException::isTemporary).isEqualTo(true);
		when(chatModel.call(any(Prompt.class))).thenThrow(new AnthropicIoException("connection reset"));
		assertThat(failure()).extracting(ModelUnavailableException::isTemporary).isEqualTo(true);
	}

	/**
	 * Asks a question that must fail.
	 *
	 * @return the failure
	 */
	private ModelUnavailableException failure() {
		try {
			service.answer(QUESTION, List.of(CONSENT), HAIKU);
		}
		catch (ModelUnavailableException ex) {
			return ex;
		}
		throw new AssertionError("The question did not fail");
	}

	/**
	 * Builds a response of the model.
	 *
	 * @param text text of the answer
	 * @param finishReason reason the answer ended, as sent by the API
	 * @param model model that answered, or {@code null}
	 * @param citations citations, or {@code null}
	 * @return the response
	 */
	private static ChatResponse response(String text, String finishReason, String model, List<Citation> citations) {
		return response(text, finishReason, model, citations, null);
	}

	/**
	 * Builds a response of the model with the tokens used.
	 *
	 * @param text text of the answer
	 * @param finishReason reason the answer ended, as sent by the API
	 * @param model model that answered, or {@code null}
	 * @param citations citations, or {@code null}
	 * @param usage tokens used, or {@code null}
	 * @return the response
	 */
	private static ChatResponse response(String text, String finishReason, String model, List<Citation> citations,
			Usage usage) {
		ChatResponseMetadata.Builder metadata = ChatResponseMetadata.builder();
		if (usage != null) {
			metadata.usage(usage);
		}
		if (model != null) {
			metadata.model(model);
		}
		if (citations != null) {
			metadata.keyValue(AnswerGenerationService.CITATIONS_KEY, citations);
		}
		return new ChatResponse(List.of(new Generation(new AssistantMessage(text),
				ChatGenerationMetadata.builder().finishReason(finishReason).build())), metadata.build());
	}

}
