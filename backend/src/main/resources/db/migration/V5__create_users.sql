CREATE TABLE app_user (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email         VARCHAR(254) NOT NULL UNIQUE,
    name          VARCHAR(100) NOT NULL,
    birth_date    DATE         NOT NULL,
    password_hash VARCHAR(255),
    role          VARCHAR(20)  NOT NULL DEFAULT 'USER',
    status        VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    deleted_at    TIMESTAMPTZ,
    CONSTRAINT app_user_role_check CHECK (role IN ('USER', 'ADMIN')),
    CONSTRAINT app_user_status_check CHECK (status IN ('PENDING', 'ACTIVE', 'DELETED'))
);

COMMENT ON TABLE app_user IS 'Users of the API';
COMMENT ON COLUMN app_user.email IS 'Unique and unchangeable; stored in lower case';
COMMENT ON COLUMN app_user.password_hash IS 'BCrypt hash of the generated password; empty until the account is activated';
COMMENT ON COLUMN app_user.created_at IS 'First registration; the monthly usage periods start on this day';
COMMENT ON COLUMN app_user.deleted_at IS 'Logical deletion; the user is removed for good 30 days later';

CREATE TABLE user_token (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id      BIGINT      NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    purpose      VARCHAR(20) NOT NULL,
    token_hash   CHAR(64)    NOT NULL UNIQUE,
    requester_ip VARCHAR(45) NOT NULL,
    expires_at   TIMESTAMPTZ NOT NULL,
    used_at      TIMESTAMPTZ,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT user_token_purpose_check CHECK (purpose IN ('ACTIVATION', 'PASSWORD_RESET', 'DELETION'))
);

CREATE INDEX user_token_user_created ON user_token (user_id, created_at);
CREATE INDEX user_token_ip_created ON user_token (requester_ip, created_at);

COMMENT ON TABLE user_token IS 'Single-use tokens sent by email to confirm an action';
COMMENT ON COLUMN user_token.token_hash IS 'SHA-256 of the token; the token itself is never stored';

CREATE TABLE refresh_token (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    BIGINT      NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    token_hash CHAR(64)    NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX refresh_token_user ON refresh_token (user_id);

COMMENT ON TABLE refresh_token IS 'Refresh tokens, rotated on each use';

CREATE TABLE api_usage (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    BIGINT      NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    kind       VARCHAR(20) NOT NULL,
    ip         VARCHAR(45) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT api_usage_kind_check CHECK (kind IN ('QUERY', 'OTHER'))
);

CREATE INDEX api_usage_user_kind_created ON api_usage (user_id, kind, created_at);
CREATE INDEX api_usage_ip_kind_created ON api_usage (ip, kind, created_at);

COMMENT ON TABLE api_usage IS 'Successful API calls, used for the monthly limits';
COMMENT ON COLUMN api_usage.kind IS 'QUERY for the API that calls the model, OTHER for the other APIs';
COMMENT ON COLUMN api_usage.ip IS 'Personal data (LGPD): removed with the user';
