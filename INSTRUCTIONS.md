# Instructions

Java 25 + Spring Boot 4 web app template. JWT auth, Spring Data JDBC, H2 in-memory, Flyway migrations.

## Prerequisites

- **Java 25** (Temurin recommended)
- **Maven 3.9+**
- `jq` and `curl` for the walkthrough below (optional)

No database or container runtime required - H2 runs in-process and is seeded from `SeedDataLoader` on first startup.

## Build and run

```bash
mvn clean verify          # build, tests, ArchUnit, Jacoco gate, Spotless, Checkstyle
mvn spring-boot:run       # http://localhost:8080
```

`mvn verify` will fail the build on any of: test failure, architectural violation, coverage drop below the configured thresholds, formatting drift, Checkstyle violation.

## Try the API

Start the app, then in another terminal:

### 1. Login as the seeded admin user

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"admin@example.com","password":"admin123"}' \
  | jq -r '.token')
echo "$TOKEN"
```

### 2. List widgets

```bash
curl -s http://localhost:8080/api/widgets -H "Authorization: Bearer $TOKEN" | jq
```

### 3. Create a widget

```bash
curl -s -X POST http://localhost:8080/api/widgets \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"name":"Sprocket","description":"A useful sprocket","quantity":42}' | jq
```

### 4. Update a widget

```bash
curl -s -X PUT http://localhost:8080/api/widgets/w-sample \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"name":"Renamed","description":"Updated","quantity":1}' | jq
```

### 5. Delete a widget (admin only)

```bash
curl -s -w "\n%{http_code}\n" -X DELETE http://localhost:8080/api/widgets/w-sample \
  -H "Authorization: Bearer $TOKEN"
```

A non-admin user (`user@example.com` / `user123`) calling `DELETE` will receive `403`.

## Browsing the API

| Tool | URL | Notes |
|------|-----|-------|
| Swagger UI | http://localhost:8080/swagger-ui/index.html | Interactive |
| OpenAPI JSON | http://localhost:8080/v3/api-docs | Machine-readable |
| H2 console | http://localhost:8080/h2-console | JDBC `jdbc:h2:mem:appdb`, user `sa`, no password |

The H2 console is enabled for convenience in local dev. Disable it (`spring.h2.console.enabled: false`) in any deployed environment.

## Seeded users

| Email | Password | Role |
|---|---|---|
| admin@example.com | admin123 | admin |
| user@example.com | user123 | user |

Plaintext passwords above are seeded by `SeedDataLoader` and BCrypt-hashed before persistence. Replace this loader (or remove it) when adapting the template - production data should not come from a hardcoded loader.

## Running tests

```bash
mvn test                                  # unit + integration tests
mvn verify                                # adds Jacoco gate, Spotless, Checkstyle
mvn test -Dtest=ArchitectureTest          # ArchUnit only
mvn test -Dtest=FlywayMigrationTest       # Flyway metadata only
```

Tests use a random H2 database per Spring context (`application-test.yml`) so contexts cannot interfere with each other.

## Security scans (CI)

- **Trivy** filesystem scan on every PR (CRITICAL/HIGH only)
- **Gitleaks** full-history secret scan on every PR
- **OWASP dependency-check** as an on-demand workflow (`workflow_dispatch`)

See [ADR 003](docs/adr/003-ci-split-trivy-nightly-owasp.md) for why OWASP is on-demand.

## Project structure

```
src/main/java/com/bjcoombs/template/
  entity/        immutable record-based aggregates
  repository/    CrudRepository interfaces
  service/       business logic
  controller/    REST endpoints + request/response records
  security/      JWT service + Spring Security config
  exception/     custom exceptions + GlobalExceptionHandler
  config/        seed loader + OpenAPI config

src/main/resources/
  application.yml
  db/migration/V1__create_schema.sql

docs/adr/        architecture decision records
CLAUDE.md        contract for AI contributors
```

## Adapting the template

1. Rename `groupId`/`artifactId` in `pom.xml`
2. Rename the package `com.bjcoombs.template`
3. Replace `Widget` with your real domain
4. Replace or remove `SeedDataLoader`
5. Set `JWT_SECRET` in any non-dev environment
6. Disable the H2 console for any deployed environment
