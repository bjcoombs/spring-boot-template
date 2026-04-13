# ADR 001: Spring Data JDBC over JPA/Hibernate

- Status: Accepted
- Date: 2026-04-10
- Deciders: Ben Coombs

## Context

JPA/Hibernate is the Spring Boot default for relational persistence, but the framework is a poor fit for an immutable, record-based domain model: entities must be mutable classes with no-arg constructors; the session tracks changes via proxies and dirty checking; lazy loading introduces hidden state that fights immutability.

This template's aggregates are immutable Java records. We need a persistence layer that does not fight that.

## Considered options

- JPA/Hibernate with mutable entity classes
- **Spring Data JDBC with record-based aggregates** (chosen)
- Plain `JdbcTemplate` / `NamedParameterJdbcTemplate`
- jOOQ

## Decision

**Spring Data JDBC with record-based aggregates.** Gives us `CrudRepository` ergonomics without the JPA session model. Aggregates are plain records with `@Id` and `@Table`. Saves are explicit. No proxies, no lazy loading, no dirty checking.

## Consequences

### Positive

- Aggregates are immutable records. Invalid states are hard to construct and impossible to mutate after.
- No `LazyInitializationException`, no session boundary confusion, no surprises serialising to JSON.
- Small mental surface: a save is a save, a query is a query.
- `AggregateReference<T, ID>` replaces `@ManyToOne` / `@OneToMany` with an explicit, typed identifier reference.
- Combined with Flyway (ADR 002), the schema is the only source of truth - no auto-DDL drift.

### Negative

- Smaller community and fewer Stack Overflow answers than JPA. Troubleshooting sometimes means reading the source.
- Spring Boot 4 removed `@DataJdbcTest`, so repository tests have to use `@SpringBootTest` + `@Transactional`. Slower than a proper slice.
- `CrudRepository.save(record)` with a non-null `@Id` performs an UPDATE, not an INSERT. Seeding records with explicit IDs must use `JdbcAggregateTemplate.insert(record)`. Codified in CLAUDE.md.
- No query derivation on nested properties, no `@EntityGraph` fetch planning. Non-trivial queries are explicit SQL via `@Query`.

## Enforcement

ADR 004 describes the ArchUnit test (`no_jpa_or_hibernate_imports`) that fails the build if anyone reintroduces JPA dependencies.
