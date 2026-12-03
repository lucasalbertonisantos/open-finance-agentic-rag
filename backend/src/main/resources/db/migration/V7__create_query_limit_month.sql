CREATE TABLE query_limit_month (
    period_start  DATE        PRIMARY KEY,
    notified_at   TIMESTAMPTZ,
    release_scope VARCHAR(10) NOT NULL DEFAULT 'NONE',
    released_at   TIMESTAMPTZ,
    released_by   BIGINT      REFERENCES app_user (id) ON DELETE SET NULL,
    CONSTRAINT query_limit_month_first_day_check CHECK (EXTRACT(DAY FROM period_start) = 1),
    CONSTRAINT query_limit_month_release_check CHECK (release_scope IN ('NONE', 'ADMIN', 'ALL'))
);

COMMENT ON TABLE query_limit_month IS 'State of the monthly limit of questions of the whole service';
COMMENT ON COLUMN query_limit_month.period_start IS 'First day of the month (UTC)';
COMMENT ON COLUMN query_limit_month.notified_at IS 'When the administrator was told that the limit was reached';
COMMENT ON COLUMN query_limit_month.release_scope IS 'Who can ask after the limit: NONE, ADMIN or ALL';
