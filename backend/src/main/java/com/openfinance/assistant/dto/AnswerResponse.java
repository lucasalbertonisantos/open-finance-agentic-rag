package com.openfinance.assistant.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.openfinance.assistant.model.Answer;
import com.openfinance.assistant.model.TokenUsage;

/**
 * Answer to a question.
 *
 * @param answer the answer
 * @param model model that answered, or {@code null} when no model was called
 * @param truncated whether the answer was cut by the limit of tokens
 * @param citations passages that support the answer
 * @param usage tokens used by the model; shown only to administrators
 */
public record AnswerResponse(String answer, String model, boolean truncated, List<CitationResponse> citations,
		@JsonInclude(JsonInclude.Include.NON_NULL) TokenUsage usage) {

	/**
	 * Creates the response from an answer.
	 *
	 * @param answer answer
	 * @param showUsage whether to show the tokens used, for administrators
	 * @return the response
	 */
	public static AnswerResponse of(Answer answer, boolean showUsage) {
		return new AnswerResponse(answer.text(), answer.model(), answer.truncated(),
				answer.citations().stream().map(CitationResponse::of).toList(), showUsage ? answer.usage() : null);
	}

}
