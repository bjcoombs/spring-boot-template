# ADR 002: Flyway versioned migrations over schema.sql

- Status: Accepted
- Date: 2026-04-10
- Deciders: Ben Coombs

## Context and problem statement

Wave 2 initially used Spring Boot's `schema.sql` mechanism for database
structure. `schema.sql` runs on every startup, is not versioned, and has
no notion of "this migration has already been applied" - it relies on
idempotent DDL or gets re-run blindly.

Once we pivoted persistence to Spring Data JDBC with immutable records
(ADR 001), the "immutability everywhere" theme made the mutable
`schema.sql` file feel inconsistent. Migrations are a natural place for
the same rule: once a migration has been applied, it must never change.
Fixes become new migrations, not edits to old ones.

## Considered options

- Spring Boot `schema.sql` / `data.sql` (the pre-pivot status quo)
- Flyway with `V<n>__<name>.sql` versioned migrations
- Liquibase with XML or YAML changelogs
- JPA auto-DDL (`ddl-auto=update`) - ruled out by ADR 001

## Decision outcome

Chosen option: **Flyway with versioned SQL migrations** in
`src/main/resources/db/migration/`, named `V<version>__<description>.sql`
(double underscore). Spring Boot auto-runs Flyway at startup before any
repository beans initialise.

### Positive consequences

- Migrations are immutable once applied. Flyway's checksum validation
  refuses to start if a previously-applied migration file has been
  edited, which catches accidental schema drift at build time.
- Schema history is linear and auditable. Each file is a point-in-time
  change with a name and a version.
- Fits the "records and records only" theme: the schema file is a
  constant, not a mutable config.
- `FlywayMigrationTest` asserts schema metadata and runs
  `flyway.validate()` in the test suite, so any broken or edited
  migration fails the build.
- Plain SQL is readable by anyone - no YAML or XML changelog DSL to
  learn.

### Negative consequences

- Two extra dependencies: `flyway-core` and `flyway-database-h2`. A
  real deployment would swap `flyway-database-h2` for
  `flyway-database-postgresql` (or equivalent).
- Fixes to a bad migration have to be new forward migrations, which is
  more verbose than editing in place. This is the point, but it is a
  cost.
- Flyway has its own learning curve for contributors who expect
  `schema.sql` or JPA auto-DDL.

## Nuance: immutability is latent infrastructure

With the current in-memory H2 database, V1 is effectively mutable: every
JVM start gets a fresh database, Flyway runs V1 from scratch, and
`flyway.validate()` passes trivially because it is comparing a checksum
against itself from milliseconds ago. Editing V1 in this state would work
without consequence.

The immutability contract is **latent infrastructure**. The moment the
database becomes persistent (Postgres, file-based H2, any production
backend), V1 becomes truly immutable and `flyway.validate()` starts
having teeth - any drift in the applied migration's checksum fails the
build. No code change is required; the tool is already wired in,
waiting for state that outlives a single JVM process.

We adopted Flyway now rather than later because switching costs are
asymmetric: adding it to a prototype is a 30-minute task; adding it to
a project that already has production data is a multi-week baseline +
reconciliation + cutover exercise. Pay the cost when it is cheap.

Practical consequence: even though editing V1 would physically work today,
we treat it as immutable. Schema changes become `V2__*.sql`, `V3__*.sql`,
etc. This rehearses the right discipline so that when the database
becomes persistent, the muscle memory is already in place.

## Notes

- Codified in CLAUDE.md under "Spring Data JDBC rules -> Schema".
- Merged in PR #14 ("docs: Codify Flyway migrations as the DB schema
  standard"), with the actual migration files landing alongside the
  JDBC pivot in PR #15.
- ADR 004 describes the ArchUnit tests that enforce related package
  boundaries.
