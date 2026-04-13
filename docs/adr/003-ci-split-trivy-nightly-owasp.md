# ADR 003: Split CI - Trivy on PR, OWASP dependency-check on-demand

- Status: Accepted
- Date: 2026-04-10
- Deciders: Ben Coombs

## Context and problem statement

Wave 2 CI used `owasp/dependency-check-maven` as the PR-time security
scanner. Even with the NVD API key wired in and the NVD database cached
between runs, the dependency-check job was taking 20+ minutes per PR
while the actual build, all 55 tests, and Jacoco completed in 37 seconds
and gitleaks finished in 5 seconds. CI was spending 99% of its wall
clock waiting for a single security scan on a project with roughly
thirty transitive dependencies.

The slowness had two second-order costs. First, the feedback loop was
so painful that it created pressure to merge PRs while the scan was
still running - a discipline slip we caught and corrected, but only
after it had happened on PR #11 and PR #15. Second, the tool's
analyzer pipeline runs ~30 language-specific scanners (Node.js, Python,
Go, Rust, .NET, Docker, and many more) most of which are irrelevant to
a pure Java project, and we could not easily prune them.

We took the opportunity of writing the security-scanning task (task 26)
to reconsider the tool.

## Considered options

- Keep OWASP dependency-check on every PR and try to speed it up (prune
  analyzers, parallelise, accept the wait)
- Replace OWASP dependency-check entirely with Trivy
- Keep OWASP dependency-check but move it to a weekly cron
- Run both: Trivy on every PR, OWASP dependency-check nightly / on demand
- Delete security scanning from CI altogether

## Decision outcome

Chosen option: **Trivy on every PR, OWASP dependency-check on demand.**
Trivy runs in `.github/workflows/ci.yml` as part of the PR pipeline.
OWASP dependency-check moved to `.github/workflows/nightly-security.yml`
with a `workflow_dispatch` trigger only. This is a proof-of-concept
repo, so the cron trigger is not enabled; the file demonstrates the
pattern a real deployment would use.

### Positive consequences

- PR CI dropped from roughly 20 minutes to roughly 44 seconds. The
  feedback loop is now fast enough that there is no temptation to merge
  early.
- Trivy uses its own vulnerability database plus NVD, so the coverage
  is comparable for Java dependency CVEs.
- The first successful Trivy run on the CI split PR immediately flagged
  a real HIGH severity CVE: `tools.jackson.core:jackson-core:3.1.0`,
  `GHSA-2m67-wjpj-xhg9`, a document-length-constraint bypass. Spring
  Boot 4.0.5's BOM was still pinning the vulnerable version. We
  overrode it via `dependencyManagement` to 3.1.1 in the same PR. This
  proved the split was a pure win rather than a speed-for-security
  trade-off: the fast scanner caught a real vulnerability the slow
  scanner would also have caught, while being 80x faster.
- OWASP dependency-check remains available for defence in depth. A
  contributor or scheduled run can invoke it via `workflow_dispatch`.

### Negative consequences

- Two tools, two sets of output to reason about. If they ever disagree
  on a finding, someone has to decide which to trust.
- The nightly workflow is a demonstration file, not a live scheduled
  job. A real deployment would need to enable the cron trigger, which
  is a governance decision not a technical one.
- Trivy's action version has to be pinned carefully. The first push of
  the CI split used a guessed-from-memory version tag that did not
  exist and failed immediately; this is a general lesson about
  verifying registry versions rather than pinning from memory.

## Notes

- Wired up in PR #17 ("ci: Split security scanning - Trivy on PR, OWASP
  on-demand"). NVD API key wiring for the dependency-check path
  landed in PR #16.
- Retro log entries: "OWASP dependency-check was taking 20+ minutes for
  a tiny Java project", "Trivy found a real HIGH severity CVE in
  Spring Boot 4.0.5's BOM", and "Merge discipline slip: merged PRs
  with dep-check still in progress".
