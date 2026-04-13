# ADR 004: ArchUnit tests enforcing CLAUDE.md rules

- Status: Accepted
- Date: 2026-04-10
- Deciders: Ben Coombs

## Context and problem statement

`CLAUDE.md` is the project's contract with AI contributors. It spells
out the persistence rule (Spring Data JDBC, not JPA), the DTO rule
(records), the logging rule (SLF4J, never `System.out`), the
dependency-injection rule (constructor injection, no field injection),
the time-type rule (`java.time`, not `java.util.Date`), and several
package-boundary rules.

In a human team, those rules would be enforced by code review. In a
project built by parallel AI teammates operating from a shared
contract, prose alone is not enough. A future contributor - human or
model - could violate any of them silently and the build would still
pass. Team norms do not scale to AI contributors unless they are
mechanically enforced.

We needed a way to encode the contract as executable tests so that
violations fail the build at the same gate as everything else.

## Considered options

- Leave the rules as prose in CLAUDE.md (status quo, relies on
  reviewer diligence)
- Checkstyle or PMD rules - widely used, but limited expressive power
  for architecture-level constraints like "entities must be records"
  or "controllers must not import repositories directly"
- ArchUnit JUnit 5 tests executed as part of `mvn verify`
- A custom Maven plugin
- Git pre-commit hooks

## Decision outcome

Chosen option: **ArchUnit JUnit tests** in
`src/test/java/com/bjcoombs/template/architecture/ArchitectureTest.java`.
They run as part of `mvn verify` and fail the build on any violation.

Rules encoded include:

- No imports from `jakarta.persistence` or `org.hibernate` anywhere.
- Types in the `domain` package must be records.
- Repositories live in `repository`; controllers live in `controller`;
  neither reaches across the boundary directly.
- No `System.out` or `System.err` access.
- No field injection (no `@Autowired` on fields).
- No `java.util.Date` or `java.util.Calendar`, except at the
  `JwtService` boundary where JJWT 0.12 still requires `java.util.Date`
  and the exception is explicit.

### Positive consequences

- Contract violations fail the build. A reviewer does not have to
  remember every rule.
- The rules are visible as executable code in one place, which is a
  form of documentation a future contributor can read and trust.
- ArchUnit's DSL is expressive enough for most architectural rules we
  wanted, including package-boundary constraints.
- Rules degrade gracefully when there are no matching classes yet, so
  adding a new architectural rule does not break the build before the
  code that would violate it exists.

### Negative consequences

- A new test dependency (`archunit-junit5`).
- Style and size rules (max class length, max method length,
  cyclomatic complexity) are not expressible in ArchUnit. Those will
  come via Checkstyle in a separate task.
- Exceptions like the JJWT `java.util.Date` carve-out are pinned to
  specific classes by name, which couples the architecture test to
  the class hierarchy. Future refactors may need to update the
  exception list.

## Notes

- Wired up in PR #18 ("test: Add ArchUnit rules enforcing CLAUDE.md
  architectural constraints").
- Together with ADR 001, this provides both the "we chose Spring Data
  JDBC" story and the "and here is the test that stops anyone putting
  JPA back" enforcement.
