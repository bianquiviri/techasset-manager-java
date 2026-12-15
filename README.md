# TechAsset Manager (Java)

Functional starting repository for RCS V2 evaluation: Vaadin UI + Spring Boot backend + Flyway-managed asset registry. All data is fictional.

## Stack (pinned)

- Java 21
- Spring Boot 3.5.16
- Vaadin 24.8.17
- Spring Data JPA / Flyway / H2 (PostgreSQL mode) for local runs; PostgreSQL profile for deployment
- Maven Wrapper (`./mvnw`, Maven 3.9.9)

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

## Runtime dependencies

- **Required:** JDK 21 (the Maven Enforcer build requires Java 21).
- **No external services required for default local run:** uses in-memory H2 (`MODE=PostgreSQL`) with Flyway migrations and fictional seed data.
- **Optional (PostgreSQL profile):** a reachable PostgreSQL instance and environment variables `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` (provide locally/CI secrets; never commit real values).
- **No Node.js/npm required at runtime:** the default `package` lifecycle builds a production Vaadin frontend bundle into the JAR; Maven downloads pinned Node v22.17.0 only at build time.
- **Network:** first build may download Maven dependencies and Vaadin frontend/npm packages; subsequent runs can use local caches.

## Run locally

```bash
./mvnw spring-boot:run
```

On Windows use `mvnw.cmd spring-boot:run`.

App: http://localhost:8080  
Health: http://localhost:8080/actuator/health

Local default uses H2 in-memory storage; data is reset when the process stops. To use PostgreSQL:

```bash
DB_URL=jdbc:postgresql://localhost:5432/techasset DB_USERNAME=techasset DB_PASSWORD=techasset \
  ./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres
```

## Packaged JAR

The default `package`/`verify` lifecycle now embeds the production Vaadin frontend bundle, so the JAR serves the UI without a Node.js installation or a separate frontend server:

```bash
./mvnw -B -ntp clean package
java -jar target/techasset-manager-0.1.0-SNAPSHOT.jar
```

Expected endpoints:

- `http://localhost:8080/actuator/health` → `{"status":"UP"}`
- `http://localhost:8080/` → HTTP 200

## Tests

Requires Java 21.

```bash
./mvnw -B -ntp clean verify
```

This verified command runs unit tests (Surefire) and integration tests (`*IT`, Failsafe). Expected result on current `developer` baseline: `Tests run: 13` + `Tests run: 3` (`BUILD SUCCESS`, 16 total, 0 failures, 0 errors).

On Windows:

```bat
mvnw.cmd -B -ntp clean verify
```

If Java 21 is not installed locally, run the same command in a JDK 21 container:

```bash
docker run --rm -v "$PWD":/workspace -v "$HOME/.m2":/root/.m2 -w /workspace \
  maven:3.9.9-eclipse-temurin-21 mvn -B -ntp clean verify
```

## Known limitations / evaluation notes

- This is a small MVP starting point, not a complete product.
- Implemented scope is asset registry/list/create/edit/status lifecycle only. Assignments, maintenance, audit, auth/roles, categories, dashboard, and REST API are not implemented.
- Default local DB is in-memory H2 (non-persistent across restarts). PostgreSQL profile is configured but should be validated against a real PostgreSQL before production use.
- No GitHub Actions/CI workflow is configured in this repository.
- Docker/deployment manifests exist under `deploy/` as templates; deployment was not validated in this cleanup.
- No real credentials, customer data, internal network details, or secrets are included.
