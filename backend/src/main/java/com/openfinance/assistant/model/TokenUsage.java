package com.openfinance.assistant.model;

/**
 * Tokens used by a call to the model.
 *
 * @param inputTokens tokens sent: instructions, passages and question
 * @param outputTokens tokens generated: reasoning and answer
 */
public record TokenUsage(int inputTokens, int outputTokens) {
}
