# AGENTS.md

Guidance for AI-assisted development in this repository. These rules are enforced by ArchUnit tests (see [ADR 004](docs/adr/004-archunit-enforcement.md)) - violations fail the build.

## Project overview

Java 25 + Spring Boot 4 web app template. JWT auth, Spring Data JDBC + Flyway persistence, ArchUnit + Jacoco enforcement, security scanning in CI. The `Widget` aggregate is a worked example of the conventions - replace or extend it when adapting the template.

## Technology stack

- Java 25, Spring Boot 4.0.5 (Spring Framework 7, Jakarta EE 11)
- Spring Data JDBC (NOT JPA - see below)
- Flyway versioned migrations
- Spring Security + JJWT (HS256)
- H2 in-memory by default (datasource URL is the only thing that needs to change for Postgres)

### Available tools

- `mvn` (Maven 3.9.x). No wrapper (`./mvnw` does not exist).
- `gh`, `jq`, `curl`, `git` and standard CLI utilities.
- H2 in-memory, Flyway-managed. No external DB process.

Run `mvn verify` before pushing: catches Spotless, tests, ArchUnit, and the coverage gate locally rather than on CI.

## Principles

- Simplicity first; Chesterton's Fence; challenge the premise.
- Correctness by construction: types over tests, schemas over conventions, compilation over runtime.
- SQL-first: when the database can enforce the invariant (WHERE predicate, CHECK, UNIQUE), let it.
- Fix the root, not the symptom. Don't loosen guardrails to make red go green.
- Epistemic clarity: calibrate confidence; name knowledge boundaries explicitly.
- Prose: hyphens, not em dashes (em dashes read as AI-generated).

## Security posture

- Every endpoint is an attack surface. Treat inputs as hostile until validated.
- Validate and normalise at trust boundaries (controllers, auth filters). Internal code assumes already-safe inputs.
- Errors never disclose internal state, stack frames, or whether a resource exists.

## Persistence: Spring Data JDBC (NOT JPA/Hibernate)

This project uses **Spring Data JDBC**. Do not add `spring-boot-starter-data-jpa`, `@Entity`, `@OneToMany`, or any Hibernate annotations. Any change that introduces JPA fails `ArchitectureTest`.

Why: JPA's lazy loading, dirty checking, and proxy model fight immutability. Spring Data JDBC is a smaller mental surface: aggregates are plain records, saved explicitly, no proxies, no session context. See [ADR 001](docs/adr/001-spring-data-jdbc-over-jpa.md).

### Spring Data JDBC rules

- **`@Table` and `@Id`** from `org.springframework.data.relational.core.mapping`.
- **Repositories**: `CrudRepository<Aggregate, IdType>`; `@Query` for custom SQL.
- **Relationships**: `AggregateReference<T, Id>` or embedded records. No `@ManyToOne`.
- **Schema**: Flyway migrations in `src/main/resources/db/migration/`, filenames `V<n>__<desc>.sql` (double underscore). Immutable once applied - new changes are new files. No `schema.sql`, `data.sql`, or JPA auto-DDL. See [ADR 002](docs/adr/002-flyway-versioned-migrations.md).
- **Seed data**: `ApplicationRunner` with explicit `JdbcAggregateTemplate.insert(record)` calls (runtime, not schema).

## Code standards (Modern Java 25)

### Immutability and type safety

- **Records for everything that can be one**: aggregates, DTOs, request bodies, response bodies, error responses, value objects.
- **`final` fields, constructor injection** for services, filters, controllers. No `@Autowired` on fields, no `@Value` field injection, no setters on service state.
- **`java.time.Instant`** (or `LocalDate`, `OffsetDateTime`). Never `java.util.Date` or `Calendar` (one exception: JJWT's `JwtBuilder` API forces `Date`, isolated to `JwtService`).
- **Immutable collections** via `List.of`, `Map.of`, `Stream.toList()`.
- **Return `Optional<T>`** when absence is legitimate; never null.

### Logging

SLF4J, parameterised (`log.debug("x={}", x)`). Never `System.out.println` (enforced by ArchUnit).

### DTOs

All request/response bodies are records. Controllers accept and return records; services accept and return records or aggregates; mapping between them is explicit (no MapStruct, no BeanUtils).

### Validation

Jakarta Bean Validation (`@NotBlank`, `@Min`, etc.) on record components. `@Valid` on the controller parameter. Validation errors surface through `GlobalExceptionHandler` as 422 responses.

### Exception handling

Custom exceptions extend `RuntimeException`. `GlobalExceptionHandler` maps them to `ErrorResponse` records with the right HTTP status. `NoResourceFoundException` is handled explicitly as 404 - the catch-all `Exception` handler must not swallow it.

### Testing

- **TDD**: every change starts with a failing test. Failing tests describe the bug, not the fix - hit the public API (controller/service); red should fail because the behaviour is wrong, not because a method doesn't exist yet.
- **No Mockito / mocks.** Prefer small test stubs or hand-rolled fakes. Mocks couple tests to call patterns and break on refactors.
- JUnit 5 + AssertJ.
- `@SpringBootTest` + `@ActiveProfiles("test")` + `@Transactional` for integration/repository tests (Spring Boot 4 removed `@DataJdbcTest`).
- The `test` profile disables `SeedDataLoader` via `@Profile("!test")` and uses a random H2 database name (see `application-test.yml`) to isolate contexts.
- For inserting records with explicit `@Id` in tests, use `JdbcAggregateTemplate.insert(record)`. `CrudRepository.save(record)` treats records with non-null IDs as UPDATE and silently no-ops on missing rows.
- For concurrency tests, omit class-level `@Transactional` and clean up in `@AfterEach` - parallel threads must see each other's committed writes.
- Test both happy and unhappy paths (validation, authorization, missing resources).
- Test names: `methodUnderTest_condition_expectedResult` or plain sentences.

## Branching

Every unit of work runs on its own branch. Nothing commits directly to `main`.

## Editor config

2-space indentation, UTF-8, LF line endings, trim trailing whitespace, end with newline. Spotless enforces formatting; Checkstyle enforces file/method size and style.
