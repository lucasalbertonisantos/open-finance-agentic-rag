ALTER TABLE api_usage ADD COLUMN best_similarity DOUBLE PRECISION;

COMMENT ON COLUMN api_usage.best_similarity IS
    'Cosine similarity between a question and its closest passage, to calibrate a minimum later; empty for the other APIs';
