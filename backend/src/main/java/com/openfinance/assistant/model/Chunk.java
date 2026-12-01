package com.openfinance.assistant.model;

/**
 * A passage of a document, with the origin needed to cite it.
 *
 * @param document name of the document the passage comes from
 * @param section part of the document, such as {@code Art. 1º}
 * @param text content of the passage
 */
public record Chunk(String document, String section, String text) {
}
