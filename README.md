# Spring Boot Template

Java 25 + Spring Boot 4 web app template. Opinionated, batteries-included starting point for a backend service with auth, persistence, and the supporting test/CI infrastructure already wired up.

## What's in the box

| Concern | Choice |
|---|---|
| Language | Java 25 (records, modern collections) |
| Framework | Spring Boot 4.0 / Spring Framework 7 |
| Persistence | Spring Data JDBC (not JPA - see [ADR 001](docs/adr/001-spring-data-jdbc-over-jpa.md)) |
| Database | H2 in-memory (swap for Postgres etc by changing the datasource URL) |
| Migrations | Flyway versioned migrations ([ADR 002](docs/adr/002-flyway-versioned-migrations.md)) |
| Auth | Spring Security + JWT (HS256, JJWT) |
| API docs | springdoc-openapi (Swagger UI at `/swagger-ui`) |
| Validation | Jakarta Bean Validation |
| Tests | JUnit 5 + AssertJ + MockMvc + Spring Security Test |
| Architecture tests | ArchUnit ([ADR 004](docs/adr/004-archunit-enforcement.md)) |
| Coverage gate | Jacoco (80% line / 60% branch overall, 85% line for controllers + services) |
| Style | Spotless (google-java-format) + Checkstyle (file/method size, magic numbers, final by default) |
| CI | GitHub Actions: build, Trivy filesystem scan, Gitleaks ([ADR 003](docs/adr/003-ci-split-trivy-nightly-owasp.md)) |
| On-demand | Nightly OWASP dependency-check workflow (`workflow_dispatch`) |
| Dependencies | Dependabot weekly grouped updates |

## Quick start

```bash
mvn clean verify          # build + tests + ArchUnit + Jacoco gate + Spotless + Checkstyle
mvn spring-boot:run       # http://localhost:8080
```

Browse:
- Swagger UI: http://localhost:8080/swagger-ui/index.html
- H2 console: http://localhost:8080/h2-console (`jdbc:h2:mem:appdb`, user `sa`, no password)

## Sample data

Seeded by `SeedDataLoader` on first startup:

| Email | Password | Role |
|---|---|---|
| admin@example.com | admin123 | admin |
| user@example.com | user123 | user |

The `Widget` aggregate is the worked CRUD example - replace it with your own domain. See [INSTRUCTIONS.md](INSTRUCTIONS.md) for an end-to-end curl walkthrough.

## Adapting the template

1. Rename `groupId` / `artifactId` in `pom.xml`
2. Rename the package `com.bjcoombs.template` to your own
3. Replace the `Widget` example with your real aggregate (entity + repository + service + controller + tests + Flyway migration)
4. Replace `SeedDataLoader` with your own data initialization, or remove it entirely
5. Set `JWT_SECRET` in any non-dev environment
6. Disable the H2 console in `application.yml` for any deployed environment

## Why these choices?

Architectural decisions are recorded in [`docs/adr/`](docs/adr/). Skim them before deviating.

Conventions for human and AI contributors are in [`AGENTS.md`](AGENTS.md) (`CLAUDE.md` symlinks to it). The `ArchitectureTest` class enforces the structural rules - drift breaks the build, not just code review.
