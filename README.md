# springboot-auth-starter

Ready-to-use auth module — login, refresh token, logout, roles, and a
seed test user — built **on top of** `springboot-api-starter`.

Depends on `springboot-api-starter` for JWT generation/validation,
`PasswordEncoder`, `AuthenticationManager`, and `BaseResponse`. This
starter adds the database layer and the actual `/api/auth/*` endpoints.

## What's included

| Package | Contents |
|---|---|
| `entity` | `BaseUser` (extendable), `Role`, `RefreshToken` |
| `repository` | `RoleRepository`, `RefreshTokenRepository` |
| `service` | `AuthService` — login / refresh / logout |
| `controller` | `AuthController` — `POST /api/auth/login`, `/refresh`, `/logout` |
| `db/auth-starter-reference` | **Reference** SQL (roles, users, user_roles, refresh_tokens, password_reset_tokens, seed). NOT run automatically: copy into your project's own `db/migration` |

## What's deliberately NOT included

**Registration.** Signup fields differ per project (CRM vs e-commerce vs
internal tool), so `/api/auth/register` is not shipped here — you write
it once in your own project (see step 4 below). Everything it needs
(`PasswordEncoder`, `RoleRepository`, your own `User` entity) is already
available to you.

## 1. Add as a dependency

```xml
<dependency>
    <groupId>com.gurpreet.authstarter</groupId>
    <artifactId>springboot-auth-starter</artifactId>
    <version>2.0.0</version>
</dependency>
```

This transitively brings in `springboot-api-starter` — you don't need to
declare that separately. Install API Starter 2.0.0 locally before building this project.

Refresh requires a consumer `UserDetailsService` and reloads current authorities and account status. Refresh tokens are opaque, stored as SHA-256 digests and rotated on use. Legacy tokens require a fresh login. Flyway is optional; consumers must explicitly configure their migration tooling and database dependencies. Stable publication remains blocked until the release gates in RELEASE_NOTES.md pass.

## 2. Extend `BaseUser` for your project's own user table

```java
@Entity
@Table(name = "users")
public class CrmUser extends BaseUser {
    private String department;
    private String employeeCode;
    // getters/setters
}
```

The base `users` table (id, username, email, password, enabled,
account_non_locked, created_at, updated_at) is described by the
reference script `db/auth-starter-reference/V2__create_users_table.sql`.
Since v1.1.0 the starter does **not** run SQL itself: copy the scripts
you need into **your own** `db/migration` folder with your project's next
version numbers, and put your extra columns directly in your `users`
table definition (or add an `ALTER TABLE` migration), as below.

```sql
-- V6__add_crm_user_fields.sql (in YOUR project's db/migration folder)
ALTER TABLE users ADD COLUMN department VARCHAR(100);
ALTER TABLE users ADD COLUMN employee_code VARCHAR(50);
```

> **Why not auto-run?** Flyway merges every `classpath:db/migration`
> folder from every jar, and version numbers are global. Starter scripts
> numbered `V1`-`V6` collided with projects that already had their own
> `V1`-`V5` ("Found more than one migration with version 1"). So since
> v1.1.0 the scripts live in `db/auth-starter-reference/` and your project
> owns the tables. Use the reference files as a starting point; keep the
> table and column names (the entities map to them).

## 3. Implement `UserDetailsService` against your entity

```java
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final CrmUserRepository userRepository; // your own JpaRepository<CrmUser, Long>

    @Override
    public UserDetails loadUserByUsername(String username) {
        CrmUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));

        return org.springframework.security.core.userdetails.User.builder()
                .username(user.getUsername())
                .password(user.getPassword())
                .disabled(!user.isEnabled())
                .accountLocked(!user.isAccountNonLocked())
                .authorities(user.getRoles().stream()
                        .map(Role::getName)
                        .toArray(String[]::new))
                .build();
    }
}
```

This is the one bean `springboot-api-starter`'s `SecurityConfig` needs
from you — everything else (filter chain, JWT filter, CORS, exception
handling) is already wired.

## 4. Write your own registration endpoint

```java
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class RegisterController {

    private final CrmUserRepository userRepository;
    private final RoleRepository roleRepository;       // from this starter
    private final PasswordEncoder passwordEncoder;      // from api-starter

    @PostMapping("/register")
    public ResponseEntity<BaseResponse<Object>> register(@Valid @RequestBody RegisterRequest req) {
        CrmUser user = new CrmUser();
        user.setUsername(req.getUsername());
        user.setEmail(req.getEmail());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setDepartment(req.getDepartment());

        Role defaultRole = roleRepository.findByName("ROLE_USER")
                .orElseThrow(() -> new IllegalStateException("ROLE_USER not seeded"));
        user.setRoles(Set.of(defaultRole));

        userRepository.save(user);
        return ResponseEntity.ok(BaseResponse.success(null, "Registered successfully", 201));
    }
}
```

## 5. Configure `application.yml`

Copy from `src/main/resources/application-sample.yml` — set your DB
connection, JWT secret (from an env var, never hardcoded), and enable
Flyway.

## 6. Roles and the seed script

`db/auth-starter-reference/V5__seed_roles_and_test_user.sql` shows how to
seed roles plus one `admin` test user with a **placeholder** password hash
(`REPLACE_WITH_REAL_BCRYPT_HASH`). It is reference only (not auto-run).
Seed the roles your app needs in your own migration. **Never ship a test
user with a known password to staging/production**; create the first admin
through a one-off script or an environment-guarded bootstrap instead. To
make a BCrypt hash for a dev user:

```java
System.out.println(new BCryptPasswordEncoder().encode("Admin@123"));
```

## API endpoints (ready to call immediately)

| Method | Path | Body | Notes |
|---|---|---|---|
| POST | `/api/auth/login` | `{ "username": "", "password": "" }` | Returns access + refresh token |
| POST | `/api/auth/refresh` | `{ "refreshToken": "" }` | Returns a new access token |
| POST | `/api/auth/logout` | `{ "refreshToken": "" }` | Revokes the refresh token |

All three are pre-registered as public endpoints in
`gurpreet.starter.security.public-endpoints` by default.

## Versioning

Semantic versioning. Since this starter depends on a specific
`springboot-api-starter` version, bump that dependency version
deliberately and note it in `CHANGELOG.md` — don't silently float on
`LATEST`.

### Phase 3–4 upgrade
Stop old application instances and clear `refresh_tokens` and `password_reset_tokens` before deploying this candidate. Existing columns store 64-character SHA-256 digests; no DDL change required. Users must log in again. Clients must atomically replace their stored refresh token after each refresh and serialize refresh requests. Replay revokes all active refresh tokens for that username; existing access JWTs remain valid until expiry. Configure HTTPS reset URL and endpoint rate limits. PasswordResetUserProvider must update the password within the same database transaction. Reset email is sent after commit, without durable retry. New password length is 12–64 characters; consuming apps must enforce encoder-specific byte limits and password policy. Expired token cleanup and cross-token concurrency verification remain pending.

## Token cleanup
Opt in with `gurpreet.authstarter.cleanup.enabled=true`. Set `cron` (default `0 0 2 * * *`) and `retention-days` (default 7) under the same prefix. Cleanup deletes only expired records older than retention. Use a single scheduler instance in clustered deployments. Apply the appropriate consumer-owned SQL in `docs/migrations` before schema validation. Existing legacy tokens must be invalidated first. Role names must remain stable while in sets.

## Release verification

See [release notes](RELEASE_NOTES.md) for mandatory checks before publication.
