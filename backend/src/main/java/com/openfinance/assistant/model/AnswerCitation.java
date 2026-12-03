package com.openfinance.assistant.model;

/**
 * A passage of a document that supports part of an answer.
 *
 * @param passage passage cited
 * @param citedText exact text the answer relies on
 */
public record AnswerCitation(Passage passage, String citedText) {
}
