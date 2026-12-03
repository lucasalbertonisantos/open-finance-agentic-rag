COMMENT ON COLUMN app_user.created_at IS 'First registration; kept when a deleted user registers again';
COMMENT ON TABLE api_usage IS 'Successful API calls, used for the monthly limits, which renew on the first day of each month (UTC)';
