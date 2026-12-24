# Phase 7B verification
Install the matching API starter with `mvn clean install`, then run `mvn clean verify` here. TokenPersistenceTest uses real JPA repositories and Spring transaction proxies with H2 by default; user persistence, JWT generation and email are mocked.

For PostgreSQL or MySQL use a **disposable empty test database only**: the test creates and drops mapped tables. Run `mvn test -Dtest=TokenPersistenceTest -Dauth.test.jdbc.url=jdbc:postgresql://localhost:5432/auth_test -Dauth.test.jdbc.user=test -Dauth.test.jdbc.password=test` (or substitute a MySQL JDBC URL). Never point this at a production database. This verifies ORM-generated schema, not consumer migration scripts.

Outstanding: concurrent login/refresh/reset, actual consumer password persistence rollback, full auto-configuration and HTTP tests, and migration verification. Do not promote to stable until these pass. No tests were executed when preparing this patch.
