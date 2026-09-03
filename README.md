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
| `db/migration` | Flyway scripts: roles, users, user_roles, refresh_tokens, seed data |

## What's deliberately NOT included

**Registration.** Signup fields differ per project (CRM vs e-commerce vs
internal tool), so `/api/auth/register` is not shipped here — you write
it once in your own project (see step 4 below). Everything it needs
(`PasswordEncoder`, `RoleRepository`, your own `User` entity) is already
available to you.

## 1. Add as a dependency

```xml
<dependency>
    <groupId>com.gurpreet.starter</groupId>
    <artifactId>springboot-auth-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

This transitively brings in `springboot-api-starter` — you don't need to
declare that separately.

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
account_non_locked, created_at, updated_at) is created by this
starter's `V2__create_users_table.sql`. If you add extra columns like
above, add your **own** migration in your project (e.g.
`V6__add_crm_user_fields.sql`) with `ALTER TABLE` statements — never
edit this starter's migration files directly.

```sql
-- V6__add_crm_user_fields.sql (in YOUR project's db/migration folder)
ALTER TABLE users ADD COLUMN department VARCHAR(100);
ALTER TABLE users ADD COLUMN employee_code VARCHAR(50);
```

> Flyway automatically merges migrations from every jar on the
> classpath under `classpath:db/migration`. Just make sure your
> project's own scripts start at `V6__` or later so they run after
> this starter's `V1`–`V5`.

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

## 6. Fix the seed password before running migrations

`V5__seed_roles_and_test_user.sql` seeds one `admin` test user for
local/dev only, but ships with a **placeholder** password hash
(`REPLACE_WITH_REAL_BCRYPT_HASH`) — no hash was generated without a
way to verify it's actually correct. Generate a real one with a
throwaway test in your project:

```java
@Test
void printHash() {
    System.out.println(new BCryptPasswordEncoder().encode("Admin@123"));
}
```

Paste the output into the migration file in place of the placeholder,
**before** running it. Delete or change this seed user before any
shared/staging/prod deploy.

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
