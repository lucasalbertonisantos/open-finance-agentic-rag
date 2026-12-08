package com.openfinance.assistant.model;

/**
 * A passage found for a question, with how close it is to the question.
 *
 * @param passage the passage
 * @param similarity cosine similarity to the question, from -1 to 1
 */
public record ScoredPassage(Passage passage, double similarity) {
}
