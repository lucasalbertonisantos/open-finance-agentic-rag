package com.openfinance.assistant.dto;

import java.util.List;

import com.openfinance.assistant.model.Answer;

/**
 * Answer to a question.
 *
 * @param answer the answer
 * @param model model that answered, or {@code null} when no model was called
 * @param truncated whether the answer was cut by the limit of tokens
 * @param citations passages that support the answer
 */
public record AnswerResponse(String answer, String model, boolean truncated, List<CitationResponse> citations) {

	/**
	 * Creates the response from an answer.
	 *
	 * @param answer answer
	 * @return the response
	 */
	public static AnswerResponse of(Answer answer) {
		return new AnswerResponse(answer.text(), answer.model(), answer.truncated(),
				answer.citations().stream().map(CitationResponse::of).toList());
	}

}
