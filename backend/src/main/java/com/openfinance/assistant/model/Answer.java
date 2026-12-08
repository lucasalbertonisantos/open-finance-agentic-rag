package com.openfinance.assistant.model;

import java.util.List;

/**
 * Answer to a question.
 *
 * @param text answer
 * @param model model that answered, or {@code null} when no model was called
 * @param citations passages that support the answer
 * @param truncated whether the answer was cut by the limit of tokens
 * @param usage tokens used by the model, or {@code null} when no model was called
 */
public record Answer(String text, String model, List<AnswerCitation> citations, boolean truncated,
		TokenUsage usage) {
}
