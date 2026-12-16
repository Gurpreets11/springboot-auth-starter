-- auth-starter reserves versions V1-V49 for its own migrations.
-- Consuming projects must start their own migrations at V50 or later.
-- (ams-crm's V6/V7 were renumbered to V50/V51 to make room for this.)
CREATE TABLE password_reset_tokens (
    id          BIGSERIAL PRIMARY KEY,
    token       VARCHAR(512) NOT NULL,
    username    VARCHAR(100) NOT NULL,
    expiry_date TIMESTAMP    NOT NULL,
    used        BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMP    NOT NULL,
    CONSTRAINT uk_password_reset_tokens_token UNIQUE (token)
);

CREATE INDEX idx_password_reset_tokens_username ON password_reset_tokens (username);
