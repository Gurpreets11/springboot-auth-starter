-- Seed baseline roles
INSERT INTO roles (name, description) VALUES ('ROLE_ADMIN', 'Full system access');
INSERT INTO roles (name, description) VALUES ('ROLE_USER', 'Standard application user');

-- Seed one test user for local/dev environments only.
-- !! CHANGE OR DELETE this user before deploying to any shared/prod environment !!
--
-- The password column below is a PLACEHOLDER, not a real BCrypt hash.
-- Generate a real one before running this migration - easiest way is a
-- one-line JUnit test in your project using the PasswordEncoder bean
-- from springboot-api-starter:
--
--   @Test
--   void printHash() {
--       System.out.println(new BCryptPasswordEncoder().encode("Admin@123"));
--   }
--
-- Then replace REPLACE_WITH_REAL_BCRYPT_HASH below with that output.
INSERT INTO users (username, email, password, enabled, account_non_locked, created_at, updated_at)
VALUES (
    'admin',
    'admin@kenstar.local',
    '$2a$10$u5TmkBQuRMmaiTWUMlP1oeu5rkEVviKP5UvRKOWkdFBlFD8Rr3x2W',
    TRUE,
    TRUE,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
);

INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u, roles r
WHERE u.username = 'admin' AND r.name = 'ROLE_ADMIN';
