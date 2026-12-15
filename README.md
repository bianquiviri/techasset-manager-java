# TechAsset Manager (Java)

Functional MVP skeleton for a fictional IT asset management portfolio project (RCS V2 evaluation).

## Stack (pinned)

- Java 21
- Spring Boot 3.5.16
- Vaadin 24.8.17 (Flow, Spring Boot starter)
- Maven (wrapper scripts included)

## What works now

- Vaadin application shell with navigation.
- Asset list with search/filter.
- Asset create and edit flow.
- Shared application contract (`AssetService` port + DTOs/commands/errors) used by UI.
- Temporary in-memory adapter (`InMemoryAssetService`) seeded with fictional demo data.
- Automated tests (service unit tests + Spring context smoke test).

## Architecture (MVP slice)

- `dev.josebianco.techasset.asset.domain`: DTOs/enums (no framework dependencies).
- `dev.josebianco.techasset.asset.application`: use-case port and commands.
- `dev.josebianco.techasset.asset.infrastructure`: adapters (in-memory now; JPA/Flyway later).
- `dev.josebianco.techasset.ui`: Vaadin views/layouts; depends on application port only.

See `docs/adr/0002-mvp-baseline-and-contracts.md` and `docs/context/CONTRACTS.md`.

## Run locally

Requires Java 21.

```bash
./mvnw spring-boot:run
```

App: http://localhost:8080

## Tests

```bash
./mvnw -B -ntp test
```

If you do not have Java 21 locally, run tests via Docker:

```bash
docker run --rm -v "$PWD":/workspace -v "$HOME/.m2":/root/.m2 -w /workspace \
  maven:3.9.9-eclipse-temurin-21 mvn -B -ntp test
```

## Notes

- No real credentials, customer data, or internal network details.
- Persistence (PostgreSQL/JPA/Flyway), security, CI, and Docker image hardening are follow-up slices owned by backend/SRE/security roles.
