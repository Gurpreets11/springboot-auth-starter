-- Baseline "users" table matching BaseUser's columns.
-- If your project's User entity (extends BaseUser) adds extra fields,
-- create your OWN migration (e.g. V6__add_crm_user_fields.sql in your
-- project's migration folder) with ALTER TABLE statements. Do not edit
-- this file directly.
CREATE TABLE users (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    username            VARCHAR(100)  NOT NULL,
    email               VARCHAR(150)  NOT NULL,
    password            VARCHAR(255)  NOT NULL,
    enabled             BOOLEAN       NOT NULL DEFAULT TRUE,
    account_non_locked  BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMP     NOT NULL,
    updated_at          TIMESTAMP     NOT NULL,
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT uk_users_email UNIQUE (email)
);
