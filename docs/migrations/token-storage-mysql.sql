-- Consumer-owned migration; assign your own Flyway version.
-- Stop old writers and invalidate legacy tokens before narrowing columns.
-- DELETE FROM refresh_tokens;
-- DELETE FROM password_reset_tokens;
ALTER TABLE refresh_tokens MODIFY COLUMN token VARCHAR(64) NOT NULL;
ALTER TABLE password_reset_tokens MODIFY COLUMN token VARCHAR(64) NOT NULL;
CREATE INDEX idx_refresh_tokens_expiry ON refresh_tokens (expiry_date);
CREATE INDEX idx_password_reset_tokens_expiry ON password_reset_tokens (expiry_date);
