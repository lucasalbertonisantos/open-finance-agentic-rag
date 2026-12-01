CREATE TABLE document (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code            VARCHAR(50)  NOT NULL UNIQUE,
    name            VARCHAR(200) NOT NULL,
    description     TEXT         NOT NULL,
    download_url    TEXT         NOT NULL,
    check_url       TEXT         NOT NULL,
    version         VARCHAR(20)  NOT NULL,
    published_at    DATE         NOT NULL,
    amended_at      DATE,
    effective_at    DATE,
    content_hash    CHAR(64),
    extracted_text  TEXT,
    status          VARCHAR(20)  NOT NULL DEFAULT 'PLANNED',
    failed_checks   INTEGER      NOT NULL DEFAULT 0,
    last_checked_at TIMESTAMPTZ,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    deactivated_at  TIMESTAMPTZ,
    CONSTRAINT document_status_check CHECK (status IN ('PLANNED', 'ACTIVE', 'REVIEW', 'DEACTIVATED')),
    CONSTRAINT document_failed_checks_check CHECK (failed_checks >= 0)
);

COMMENT ON TABLE document IS 'Documents covered by the assistant and the state of their sources';
COMMENT ON COLUMN document.code IS 'Identifies the document and selects its implementation';
COMMENT ON COLUMN document.check_url IS 'Where to find out whether there is a newer version';
COMMENT ON COLUMN document.published_at IS 'Original publication in the official gazette, or release date of the version for manuals and APIs';
COMMENT ON COLUMN document.amended_at IS 'Publication of the latest amendment included in the version';
COMMENT ON COLUMN document.effective_at IS 'Date the version became mandatory, empty when not confirmed';
COMMENT ON COLUMN document.content_hash IS 'SHA-256 of the downloaded content';
COMMENT ON COLUMN document.failed_checks IS 'Consecutive 404 or 410 responses from the source';
