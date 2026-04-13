# CLAUDE.md

Guidance for Claude Code (and other AI contributors) when working in this repository.

## Project overview

Java 25 + Spring Boot 4 web app template. JWT auth, Spring Data JDBC + Flyway persistence, ArchUnit + Jacoco enforcement, security scanning in CI. The `Widget` aggregate is a worked example of the conventions - it should be replaced or extended when the template is used in anger.

## Technology stack

- Java 25, Spring Boot 4.0.5 (Spring Framework 7, Jakarta EE 11)
- Spring Data JDBC (NOT JPA - see below)
- Flyway versioned migrations
- Spring Security + JJWT (HS256)
- H2 in-memory by default (datasource URL is the only thing that needs to change for Postgres)

## Persistence: Spring Data JDBC (NOT JPA/Hibernate)

This template uses **Spring Data JDBC**. Do not add `spring-boot-starter-data-jpa`, `@Entity`, `@OneToMany`, or any Hibernate annotations. Any change that introduces JPA fails `ArchitectureTest`.

Why: JPA's lazy loading, dirty checking, and proxy model fight immutability. Spring Data JDBC is a smaller mental surface: aggregates are plain records, saved explicitly, no proxies, no session context.

### Rules

- **Aggregates are records**: `public record Widget(@Id String id, String name, ...) {}`
- **`@Table` and `@Id`** from `org.springframework.data.relational.core.mapping`
- **Repositories** extend `CrudRepository<Aggregate, IdType>`. Use `@Query` for custom SQL.
- **Relationships**: `AggregateReference<Target, IdType>`. No `@ManyToOne`, no lazy loading, no cascades.
- **Schema**: Flyway in `src/main/resources/db/migration/`, filenames `V<n>__description.sql` (double underscore). Migrations are immutable once applied - schema changes go into new files.
- **Seed data**: `ApplicationRunner` with explicit `repository.save` or `JdbcAggregateTemplate.insert` calls. Flyway does schema; the seed loader does data.

## Code standards

### Immutability and type safety

- **Records** for aggregates, DTOs, request/response bodies, value objects.
- **`final` fields, constructor injection** for services, filters, controllers. No `@Autowired` on fields, no `@Value` field injection, no setters on service state.
- **`java.time.Instant`** (or `LocalDate`, `OffsetDateTime`). Never `java.util.Date` or `Calendar` (one exception: JJWT's `JwtBuilder` API forces `Date`, isolated to `JwtService`).
- **Immutable collections** via `List.of`, `Map.of`, `Stream.toList()`.
- **Return `Optional<T>`** when absence is legitimate; never null.

### Logging

```java
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

private static final Logger log = LoggerFactory.getLogger(MyClass.class);
log.debug("Processing value: {}", value);  // Parameterised, not concatenated
```

Never `System.out.println` (enforced by ArchUnit's `NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS`).

### DTOs

All request/response bodies are records. Mapping between DTOs and aggregates is explicit (no MapStruct, no BeanUtils).

### Validation

Jakarta Bean Validation (`@NotBlank`, `@Min`, etc.) on record components. `@Valid` on the controller parameter. Validation errors surface through `GlobalExceptionHandler` as 422 responses.

### Exception handling

Custom exceptions extend `RuntimeException`. `GlobalExceptionHandler` maps them to `ErrorResponse` records with the right status. `NoResourceFoundException` is handled explicitly as 404 - the catch-all `Exception` handler must not swallow it.

### Testing

- JUnit 5 + AssertJ
- `@SpringBootTest` + `@ActiveProfiles("test")` + `@Transactional` for integration/repository tests (Spring Boot 4 removed `@DataJdbcTest`).
- The `test` profile disables `SeedDataLoader` via `@Profile("!test")` and uses a random H2 database name (see `application-test.yml`) to isolate contexts.
- For inserting records with explicit `@Id` in tests, use `JdbcAggregateTemplate.insert(record)`. `CrudRepository.save(record)` treats records with non-null IDs as UPDATE and silently no-ops on missing rows.
- Test both happy and unhappy paths (validation, authorization, missing resources).
- Test names: `methodUnderTest_condition_expectedResult` or plain sentences.

## Editor config

2-space indentation, UTF-8, LF, trim trailing whitespace, end with newline. Spotless enforces formatting; Checkstyle enforces file/method size and style.
