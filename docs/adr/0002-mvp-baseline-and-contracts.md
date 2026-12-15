# ADR 0002 — MVP baseline and shared contracts

- Status: accepted for M0/M1 integration; owner approval still required for publication/release.
- Date: 2026-12-15 (updated after PR #77/#78 integration)

## Context

The repository had no executable application. The immediate objective is a genuinely functional starting repository for RCS V2 evaluation with a Vaadin UI and a backend-ready architecture.

## Decision

- Baseline: Java 21, Spring Boot 3.5.16, Vaadin 24.8.17, Maven (wrapper config). Versions pinned in `pom.xml`; Java enforced via Maven Enforcer.
- Architecture: modular monolith, package-by-feature. UI package root is `dev.josebianco.techasset.ui`; backend root is `com.bianquiviri.techasset`.
- Canonical asset contract: backend `com.bianquiviri.techasset.application.asset.AssetService` with `AssetCommand`, `AssetResponse`, `AssetStatus`, and domain exceptions. Details in `docs/context/CONTRACTS.md`.
- The temporary in-memory adapter/duplicate DTOs created in PR #77 are removed. Vaadin views now consume the canonical application service; JPA, Flyway and H2/PostgreSQL profiles remain backend-owned.
- Lifecycle is explicit: creation starts `AVAILABLE`; edit changes details, `changeStatus` changes lifecycle through validated transitions; asset tag is stable identity.
- Root Spring Boot class is `com.bianquiviri.techasset.TechAssetManagerApplication`, scanning backend packages plus `dev.josebianco.techasset.ui` so Vaadin routes are discovered in one context.

## Consequences

- One contract, one application context and no duplicate ID/type model. UI can be replaced or extended without touching persistence; backend can evolve without UI repository access.
- H2 in PostgreSQL mode is the offline default so the repository is runnable/testable without secrets; the PostgreSQL profile is for deployment.
- Risk: status transitions exposed in the edit form must match backend rules; this is covered by UI contract tests and backend domain tests.

## Verification

- `mvn -B -ntp clean verify` on the integration branch (Java 21 via Docker) must pass before PR.
- Evidence is recorded in `docs/context/HANDOFF.md` and the PR description.
