# 2.0.0 — staged release notes

Not approved for publication. Version changes are staged for local verification only.

## Changes
- Opaque hashed refresh/reset tokens, rotation, replay revocation, password reset validation and opt-in cleanup.
- Breaking: invalidate legacy refresh/reset tokens; apply consumer-owned migrations; replace refresh token after every refresh. Logout does not revoke existing access JWTs.
- Maven coordinates: `com.gurpreet.authstarter:springboot-auth-starter:2.0.0`; API dependency: `com.gurpreet.starter:springboot-api-starter:2.0.0`.

## Mandatory release gates
- Resolve user-level concurrent login/refresh/reset races and test them.
- Verify PostgreSQL/MySQL migrations, real consumer password persistence rollback, full auto-configuration and HTTP flows.
- Verify both starters together on Java 17 and 21, review dependency compatibility and vulnerabilities, and pass CI.
- Publish API first, then Auth; tag only exact published commits after verification.

Uploaded reports show 12 passing tests; no fresh Maven build was executed for this patch.
