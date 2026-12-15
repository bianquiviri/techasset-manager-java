# TechAsset Manager (Java)

Functional starting repository for RCS V2 evaluation: Vaadin UI + Spring Boot backend + Flyway-managed asset registry. All data is fictional.

## Stack (pinned)

- Java 21
- Spring Boot 3.5.16
- Vaadin 24.8.17
- Spring Data JPA / Flyway / H2 (PostgreSQL mode) for local runs; PostgreSQL profile for deployment
- Maven (wrapper scripts included)

## What works now

- Vaadin application shell with drawer navigation.
- Asset list with search backed by the real application service.
- Asset create/edit form using canonical commands/DTOs and backend validation.
- Lifecycle status changes through validated backend transitions.
- Five fictional seeded assets on an empty local database.
- Unit/integration tests for domain, service, persistence and UI contract mapping.

## Architecture

- `com.bianquiviri.techasset.domain` — asset aggregate and lifecycle rules (no framework dependencies).
- `com.bianquiviri.techasset.application` — use-case service, commands, DTO and repository port.
- `com.bianquiviri.techasset.infrastructure` — JPA adapter, Flyway migration and seeder.
- `dev.josebianco.techasset.ui` — Vaadin views/layouts; consumes the application service only.

See `docs/adr/0002-mvp-baseline-and-contracts.md` and `docs/context/CONTRACTS.md`.

## Run locally

Requires Java 21.

```bash
./mvnw spring-boot:run
```

App: http://localhost:8080. Local default uses H2 in PostgreSQL mode; no external database or secrets are needed. To use PostgreSQL, activate the `postgres` profile with host-provided `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` (never commit real values).

## Tests

```bash
./mvnw -B -ntp clean verify
```

If Java 21 is not installed locally:

```bash
docker run --rm -v "$PWD":/workspace -v "$HOME/.m2":/root/.m2 -w /workspace \
  maven:3.9.9-eclipse-temurin-21 mvn -B -ntp clean verify
```

## Scope notes

- No real credentials, customer data, internal network details or deployment performed.
- SRE/QA/security M0 items (CI, Docker image, authorization matrix, browser tests, branch protection) remain separate role-owned work and are not claimed by this slice.
