# Changelog

All notable changes to this project are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/).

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