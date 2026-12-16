# springboot-auth-starter — Project Documentation

**Package:** `com.gurpreet.authstarter`
**Type:** Reusable Spring Boot starter (JAR library, not a runnable app)
**Depends on:** `springboot-api-starter`
**Database:** Entities map to `roles`, `users`, `user_roles`, `refresh_tokens`, `password_reset_tokens`; reference SQL ships in `db/auth-starter-reference` (copy into your project; not auto-run since v1.1.0)

This is the second layer, built on top of `springboot-api-starter`. It
adds a ready-to-use login/refresh/logout flow with real database
tables — so a new project doesn't just get JWT *validation* (from
`api-starter`) but a complete, working authentication flow with almost
no code of its own.

---

## 1. Why it's a separate project from `springboot-api-starter`

`springboot-api-starter` deliberately has no database and no opinion on
what a "User" looks like — every project's user schema is different.
`springboot-auth-starter` sits one layer up: it owns the **generic**
parts of a user schema (roles, refresh tokens, and a *baseline* users
table) while staying extensible for project-specific fields via
`BaseUser`. This mirrors how Spring itself layers
`spring-boot-starter-security` (core) vs. something built on top of it
for a full auth flow.

---

## 2. Package structure

```
com.gurpreet.authstarter
├── autoconfigure/
│   └── AuthStarterAutoConfiguration.java
├── entity/
│   ├── BaseUser.java       (@MappedSuperclass — extend this)
│   ├── Role.java
│   └── RefreshToken.java
├── repository/
│   ├── RoleRepository.java
│   └── RefreshTokenRepository.java
├── service/
│   └── AuthService.java
├── controller/
│   └── AuthController.java
└── dto/
    ├── LoginRequest.java
    ├── LoginResponse.java
    └── RefreshTokenRequest.java

src/main/resources/db/auth-starter-reference/   (reference only, not run automatically)
├── V1__create_roles_table.sql
├── V2__create_users_table.sql
├── V3__create_user_roles_table.sql
├── V4__create_refresh_tokens_table.sql
└── V5__seed_roles_and_test_user.sql
```

---

## 3. Entities

### 3.1 `BaseUser` (`@MappedSuperclass`)

Deliberately **not** a concrete `@Entity` — projects extend it to add
their own fields without forking the base schema:

```java
@Entity
@Table(name = "users")
public class CrmUser extends BaseUser {
    private String department;
}
```

Base columns: `id`, `username`, `email`, `password`, `enabled`,
`accountNonLocked`, `roles` (many-to-many via `user_roles`),
`createdAt`, `updatedAt`.

### 3.2 `Role`

A normal, concrete, shared entity — roles rarely need per-project
fields, so unlike `User` this isn't extendable. `id`, `name` (e.g.
`ROLE_ADMIN`), `description`.

### 3.3 `RefreshToken`

Stores `token`, `username` (as a plain `String`, **not** a JPA relation
to a concrete User entity — this is what keeps `AuthService` fully
decoupled from whatever `User` subclass each project defines),
`expiryDate`, `revoked`, `createdAt`.

---

## 4. Auto-configuration

```java
@AutoConfiguration
@ConditionalOnWebApplication
@Import({
        AuthService.class,
        AuthController.class
})
public class AuthStarterAutoConfiguration { }
```

Registered automatically via
`META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`.

> **Fixed during integration:** this class originally also declared
> `@EntityScan(basePackages = "com.gurpreet.authstarter.entity")` and
> `@EnableJpaRepositories(basePackages = "com.gurpreet.authstarter.repository")`.
> The moment *any* `@EnableJpaRepositories` exists anywhere in a Spring
> context, Boot's **default** repository scanning (which normally scans
> downward from the consuming app's own package) is disabled entirely —
> not narrowed. This silently broke the consuming project's own
> repositories (e.g. `CrmUserRepository` in `ams-crm` was never
> registered). **Fix:** removed both annotations from this class. The
> consuming project's main `@SpringBootApplication` class must now
> declare `@EntityScan`/`@EnableJpaRepositories` explicitly, covering
> BOTH its own packages and `com.gurpreet.authstarter`. See this
> starter's README for the exact snippet.

---

## 5. `AuthService` — login / refresh / logout

Does **not** touch a concrete `User` entity at all. Authentication is
delegated entirely to Spring Security's `AuthenticationManager`, which
in turn calls whichever `UserDetailsService` the consuming project has
implemented against its own `User` subclass. This is what keeps this
starter reusable across projects with completely different user
schemas.

| Method | What it does |
|---|---|
| `login(LoginRequest)` | Authenticates via `AuthenticationManager`, issues an access + refresh token, stores the refresh token (deleting any previous one for that user — one active refresh token per user) |
| `refresh(RefreshTokenRequest)` | Validates the stored refresh token isn't expired/revoked, issues a new access token (refresh token itself stays valid until its own expiry) |
| `logout(RefreshTokenRequest)` | Marks the refresh token as `revoked` |

## 6. `AuthController` — ready-to-use endpoints

| Method | Path | Body |
|---|---|---|
| POST | `/api/auth/login` | `{ "username": "", "password": "" }` |
| POST | `/api/auth/refresh` | `{ "refreshToken": "" }` |
| POST | `/api/auth/logout` | `{ "refreshToken": "" }` |

**Deliberately does NOT include `/api/auth/register`** — signup fields
differ per project (CRM vs e-commerce vs internal tool). Consuming
projects write their own registration controller using
`RoleRepository` (from here) + `PasswordEncoder` (from `api-starter`) +
their own `User` entity. See `ams-crm`'s `RegisterController` for a
working example.

---

## 7. Database migrations

**Since v1.1.0 these scripts are reference only.** They used to sit in
`db/migration` and were merged into every consuming project's Flyway
run, which clashed with projects that already had their own `V1`-`V5`.
They now live in `db/auth-starter-reference/`; the consuming project copies
them into its own `db/migration` under its own version numbers and owns
the tables:

| Version | Creates |
|---|---|
| `V1` | `roles` table |
| `V2` | baseline `users` table (matches `BaseUser`'s columns) |
| `V3` | `user_roles` join table |
| `V4` | `refresh_tokens` table |
| `V5` | seed data: `ROLE_ADMIN`, `ROLE_USER`, one test `admin` user |

> **Fixed during integration:** `V1`, `V2`, `V4` originally used
> MySQL's `AUTO_INCREMENT` syntax, which fails on PostgreSQL with a
> hard syntax error. Rewrote all three to use PostgreSQL-compatible
> `BIGSERIAL`. (`V3` and `V5` were already standard ANSI SQL —
> unaffected.)

**Consuming projects copy these files into their own migrations.** Extra
columns on `User` go into the project's own `users` migration (or an
`ALTER TABLE` migration with the project's next version number).

**Seed password caveat:** the reference `V5` test `admin` user has a
placeholder password hash (`REPLACE_WITH_REAL_BCRYPT_HASH`). If you copy
it, generate a real hash (`new BCryptPasswordEncoder().encode(...)`),
and never ship a known-password user to staging or production.

---

## 8. Configuration reference

Uses `springboot-api-starter`'s `gurpreet.starter.jwt.*` properties for
token expiry (no separate config of its own). Also needs standard
Spring Boot datasource + Flyway config from the consuming project:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/yourdb
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
  flyway:
    enabled: true
    baseline-on-migrate: true
    schemas: yourschema   # if not using the default "public" schema
```

---

## 9. Known issue log

| Issue | Root cause | Fix |
|---|---|---|
| `Unsupported Database: PostgreSQL 18.6` | `flyway-database-postgresql` module missing from classpath (separated out of `flyway-core` since Flyway 10) | Added explicit `flyway-database-postgresql` dependency + bumped `flyway.version` in the consuming project |
| `syntax error at or near "AUTO_INCREMENT"` | Migrations written with MySQL syntax | Rewrote `V1`, `V2`, `V4` to use `BIGSERIAL` |
| Consuming project's own `@Repository` beans not found | `@EnableJpaRepositories` in this starter's auto-configuration disabled Boot's default scanning app-wide | Removed scanning annotations from this starter; consuming project now declares them explicitly, covering both packages |

---

## 10. Current status

✅ Compiles and installs cleanly (`mvn clean install`)
✅ Verified working end-to-end via `ams-crm`: register → login → protected call → refresh, all confirmed
✅ Login verified to work with any identifier `CustomUserDetailsService` resolves (username, email, mobile number — implemented in `ams-crm`, no changes needed here)
✅ Version `1.0.0`
