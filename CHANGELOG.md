# Changelog

## [2.0.0] — planned, not released

- Opaque hashed refresh/reset tokens, rotation, replay revocation, password reset validation and opt-in cleanup.
- Breaking: invalidate legacy refresh/reset tokens; apply consumer-owned migrations; replace refresh token after every refresh. Logout does not revoke existing access JWTs.
- Maven coordinates: `com.gurpreet.authstarter:springboot-auth-starter:2.0.0`; API dependency: `com.gurpreet.starter:springboot-api-starter:2.0.0`.

Publication pending mandatory checks in RELEASE_NOTES.md.

## Phase 7E — database integration fixes
- Explicitly map token timestamp columns to the migration schema.
- Run database integration test JVMs in UTC while retaining the JaCoCo agent.

## Phase 7B — persistence verification
- Add Spring/JPA transaction regression tests with H2 and configurable external test database.
- Document verification limitations and outstanding release gates.

## Phase 7A — partial security hardening
- Enforce a conservative 72 UTF-8 byte password limit on reset.
- Validate reset URL and positive expiry at password reset bean creation.
- User-level concurrency and database integration tests remain pending.

## [2.0.0-RC1] — Phase 2
- Reject unauthenticated login results and validate refresh JWT before database lookup.
- Bound request sizes and exclude credentials and tokens from generated toString methods.
- Revoke refresh tokens using an idempotent update. Expired rows remain for later cleanup.
- Logout does not invalidate already issued access JWTs.


All notable changes to this project are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/).

## [2.0.0-RC1] — Phase 1
- Align API dependency and Lombok processor; make Flyway optional.
- Order servlet auth auto-configuration after API auto-configuration.
- Use typed refresh parsing and reload current user authorities and account status.
- Legacy refresh tokens require re-login. Rotation and hashing remain pending.

## [1.1.0]
### Changed
- **Breaking for Flyway:** the bundled SQL scripts moved from `db/migration` to
  `db/auth-starter-reference` so they are NO LONGER run automatically. They collided with
  the consuming project's own `V1`-`V5` migrations ("Found more than one migration with
  version 1"). Copy the scripts you need into your project as its own `V<next>` migrations.
- The seed script (`V5`) creates a test `admin` user: never copy that part to production.

## [Unreleased]

## [Unreleased]
### Changed
- Sample `application.yml` updated to include `/swagger-ui.html` and `/webjars/**` in `public-endpoints`, keeping it in sync with `springboot-api-starter`'s fix (no Java code changes in this repo)

## [1.0.0] - 2026-09-03
### Added
- `BaseUser` (`@MappedSuperclass`) — extendable base entity for project-specific user tables
- `Role` and `RefreshToken` entities, shared across all projects
- `RoleRepository`, `RefreshTokenRepository`
- `AuthService` — login, refresh, logout, fully decoupled from any concrete `User` entity
- `AuthController` — `POST /api/auth/login`, `/api/auth/refresh`, `/api/auth/logout`
- `AuthStarterAutoConfiguration` for zero-config wiring on top of `springboot-api-starter`
- Flyway migrations: `roles`, `users` (baseline), `user_roles`, `refresh_tokens`, and seed data (`ROLE_ADMIN`, `ROLE_USER`, one test `admin` user)
- Sample `application.yml` with datasource, Flyway, JWT and CORS configuration
- `README.md` covering setup, extending `BaseUser`, implementing `UserDetailsService`, and writing a project-specific registration endpoint

### Notes
- Registration endpoint intentionally not included — signup fields differ per project
- Seed test user ships with a placeholder password hash; must be replaced with a real BCrypt hash before running migrations
### Phase 3–4 (candidate)
- Opaque random refresh/reset tokens; SHA-256 digests in existing token columns.
- Refresh rotation preserves original expiry; replay revokes active tokens for username.
- Reset consumes token under row lock and revokes refresh tokens; email after commit.
- Consumer deployment: stop old instances, delete all rows from refresh_tokens and password_reset_tokens, deploy together. Clients must replace refresh token after every refresh. Existing access JWTs expire normally.
- Configure HTTPS reset URL and rate limits. Password provider must participate in the same transaction. Cross-token concurrency, email timing and delivery reliability require further integration testing.

### Phase 5
- Protect entity string representations, align token hash lengths, add expiry indexes and opt-in cleanup.

### Phase 6
- Add token utility and cleanup unit tests, JaCoCo reporting and cross-repository CI verification.
