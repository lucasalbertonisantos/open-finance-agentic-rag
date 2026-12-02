package com.openfinance.assistant.model;

import com.openfinance.assistant.entity.Document;

/**
 * A document with the number of its chunks.
 *
 * @param document registered document
 * @param chunkCount number of chunks saved for it
 */
public record DocumentOverview(Document document, long chunkCount) {
}
