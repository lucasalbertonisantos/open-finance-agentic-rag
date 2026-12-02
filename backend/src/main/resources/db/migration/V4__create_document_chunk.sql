CREATE TABLE document_chunk (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    document_id BIGINT       NOT NULL REFERENCES document (id) ON DELETE CASCADE,
    position    INTEGER      NOT NULL,
    section     VARCHAR(500) NOT NULL,
    text        TEXT         NOT NULL,
    token_count INTEGER      NOT NULL,
    embedding   vector(384)  NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT document_chunk_position_unique UNIQUE (document_id, position),
    CONSTRAINT document_chunk_position_check CHECK (position >= 0),
    CONSTRAINT document_chunk_token_count_check CHECK (token_count > 0)
);

COMMENT ON TABLE document_chunk IS 'Passages of the documents with their embeddings, used to find the sources of an answer';
COMMENT ON COLUMN document_chunk.position IS 'Order of the chunk in its document, starting at 0';
COMMENT ON COLUMN document_chunk.section IS 'Label used in citations, such as Art. 38 (part 2 of 4)';
COMMENT ON COLUMN document_chunk.token_count IS 'Tokens of the embedded text, counted by the tokenizer of the model';
COMMENT ON COLUMN document_chunk.embedding IS 'Normalized embedding of multilingual-e5-small';
