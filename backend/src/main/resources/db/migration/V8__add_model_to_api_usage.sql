ALTER TABLE api_usage ADD COLUMN model VARCHAR(100);

COMMENT ON COLUMN api_usage.model IS 'Model that answered a question; empty for the other APIs';
