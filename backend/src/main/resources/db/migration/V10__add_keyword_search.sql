-- Keyword search, combined with the vector search (hybrid search).
-- unaccent lets "transacoes" find "transações"; the Portuguese stemmer makes "tarifa" and
-- "tarifas" the same term and drops words such as "de" and "que".
CREATE EXTENSION IF NOT EXISTS unaccent;

CREATE TEXT SEARCH CONFIGURATION portuguese_unaccent (COPY = portuguese);
ALTER TEXT SEARCH CONFIGURATION portuguese_unaccent
    ALTER MAPPING FOR hword, hword_part, word WITH unaccent, portuguese_stem;

-- Calculated by PostgreSQL from the section and the text, for the existing chunks too
ALTER TABLE document_chunk
    ADD COLUMN search_vector tsvector
    GENERATED ALWAYS AS (to_tsvector('portuguese_unaccent'::regconfig, section || ' ' || text)) STORED;

-- Inverted index: for each term, the chunks that contain it
CREATE INDEX document_chunk_search_vector_idx ON document_chunk USING GIN (search_vector);

COMMENT ON COLUMN document_chunk.search_vector IS
    'Terms of the section and the text, without accents and reduced to their stem, for the keyword search';
