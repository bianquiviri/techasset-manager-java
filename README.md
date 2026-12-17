# Identity Reconciliation & Convergence Engine — Functional Baseline

This repository contains the pre-RCS v2 functional baseline of a Distributed Identity Reconciliation & Convergence Engine. The baseline is intentionally limited to two capabilities:

1. **Identity Registry** — register data sources and identity records, validate required fields, and reject duplicate external identifiers within the same source.
2. **Basic Identity Matching** — reconcile synthetic verified references by exact match within the same namespace, generate identity clusters, and expose matching evidence through the REST API.

This document describes the implemented baseline only. Features listed under **Planned future work** are not implemented.

## Implemented functional baseline

- **Data source registration**: `POST /api/sources`, `GET /api/sources`.
- **Identity record management**: `POST /api/sources/{sourceCode}/records`, `GET /api/records`, `GET /api/records/{recordId}`.
- **Synthetic verified references**: each record may include typed references such as `NATIONAL_ID`, `EMAIL`, or `ASSET_SERIAL`.
- **Required-field validation** for API/domain commands.
- **Duplicate rejection** for the same `externalIdentifier` within the same data source (HTTP `409 Conflict` plus a database constraint).
- **Exact verified-reference matching** using `(namespace, referenceType, referenceValue)`.
- **Deterministic identity clusters** built as connected components of exact matches.
- **Match evidence** exposed by `POST /api/reconciliations`, `GET /api/clusters`, and `GET /api/clusters/{clusterId}`.
- **Plain JDBC PostgreSQL persistence** with no JPA and no `JdbcTemplate`.
- **Idempotent schema initialization** at application startup.
- **Optional synthetic demo data** using the `demo` Spring profile.
- **Automated JUnit 5 tests** runnable with `mvn clean verify` without Docker or external services.

## Planned future work — not implemented

The following items are outside the functional baseline:

- Distributed synchronization between nodes or environments.
- Advanced conflict resolution.
- Incremental reconciliation or recalculation.
- Concurrency control beyond the current on-demand rebuild behavior.
- Large-scale identity simulations.
- REST API authentication and authorization.
- User interface.

## Technology stack and constraints

- Java 21
- Maven
- Spring Boot
- JUnit 5
- PostgreSQL accessed with plain JDBC
- DDD, hexagonal architecture, and SOLID principles
- No JPA and no `JdbcTemplate`
- Domain layer independent of Spring and persistence implementation
- Synthetic demo data only; no real customer data or credentials
- Application runs natively with Maven or as a packaged JAR
- Docker is optional and used only for local PostgreSQL and pgAdmin infrastructure

The application can run against a native PostgreSQL installation, including an offline Linux desktop, without Docker.

## Architecture

```text
com.acme.idrecon
  domain/                     # Pure Java: entities/value objects/invariants, matching service, exceptions
  application/                # Use cases and ports (TransactionRunner, repositories), orchestration
  adapters/
    in/rest/                  # Spring MVC controllers, DTOs, validation, error handling
    out/persistence/jdbc/     # Plain JDBC repositories and transaction adapter
  bootstrap/                  # Spring wiring, schema initializer, demo data loader
```

Dependency rule:

```text
domain <- application <- adapters/bootstrap
```

Baseline matching rule: two records match when they share an exact verified reference with the same `(namespace, referenceType, referenceValue)`. Clusters are deterministic connected components. Evidence is stored for each matching pair/reference.

## Configuration

Local configuration is centralized in `.env`, which must not be committed. A safe template is provided as `.env.example`.

```bash
cp .env.example .env
# Edit .env and set DB_PASSWORD. Adjust DB_URL, DB_USER, DB_PORT, and DB_NAME if needed.
```

Environment variables used by Spring Boot and/or Docker Compose:

| Variable | Application default | Purpose |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:${DB_PORT:5433}/${DB_NAME:identity_engine}` | Full JDBC URL used by Spring Boot |
| `DB_USER` | `identity_user` | Database user used by Spring Boot and Compose |
| `DB_PASSWORD` | empty | Database password used by Spring Boot and Compose. Required for real PostgreSQL authentication |
| `DB_NAME` | `identity_engine` | Database name used by Compose and the default `DB_URL` |
| `DB_PORT` | `5433` | Host port used by Compose and the default `DB_URL` |
| `SERVER_PORT` | `8080` | HTTP port used by the application |
| `SPRING_PROFILES_ACTIVE` | empty | Spring profile; use `demo` to load synthetic demo data |
| `PGADMIN_DEFAULT_EMAIL` | `admin@example.local` | pgAdmin login email, Compose only |
| `PGADMIN_DEFAULT_PASSWORD` | `change-me` in the template | pgAdmin password, Compose only |
| `PGADMIN_PORT` | `5050` | pgAdmin host port, Compose only |

`DB_PASSWORD` has no real default value. If it is not provided, PostgreSQL authentication fails. See **Troubleshooting**.

## Option A — Native PostgreSQL without Docker

This is the recommended path when Docker is unavailable, including offline Linux desktops.

1. Install and start PostgreSQL locally.
2. Create the database and user, for example:

```sql
CREATE USER identity_user WITH PASSWORD 'change-me';
CREATE DATABASE identity_engine OWNER identity_user;
```

3. Configure `.env`:

```bash
cp .env.example .env
# Native PostgreSQL example:
# DB_URL=jdbc:postgresql://localhost:5432/identity_engine
# DB_USER=identity_user
# DB_PASSWORD=change-me
```

4. Start the application natively:

```bash
./scripts/run-app.sh
# or with synthetic demo data:
./scripts/run-app.sh --demo
```

## Option B — Optional local infrastructure with Docker Compose

Docker is optional. It is used only to provide local PostgreSQL and pgAdmin infrastructure. The Java application still runs natively and is not containerized.

1. Configure `.env`:

```bash
cp .env.example .env
# Set DB_PASSWORD, and optionally DB_PORT, DB_NAME, and DB_USER.
```

2. Start only the infrastructure:

```bash
docker compose up -d
```

3. Start the application natively in another terminal:

```bash
./scripts/run-app.sh --demo
```

Default infrastructure ports:

- PostgreSQL: `localhost:5433`
- pgAdmin: `http://localhost:5050`

If a native PostgreSQL instance or another container already uses the same port, use that existing instance by adjusting `.env`, or choose a different `DB_PORT` and update `DB_URL`. Do not delete existing database volumes or data without explicit approval.

## Native startup script

`scripts/run-app.sh` loads `.env` when present, checks that `DB_PASSWORD` is defined, prints non-secret configuration values, and starts the application:

```bash
./scripts/run-app.sh            # mvn spring-boot:run
./scripts/run-app.sh --demo     # enable the demo profile
./scripts/run-app.sh --jar      # run the packaged JAR; build it first if missing
```

When `JAVA_HOME` is not defined, the script tries to select Java 21 automatically on macOS using `/usr/libexec/java_home -v 21`, or Homebrew OpenJDK 21 when available.

A lightweight database connectivity check is also provided:

```bash
./scripts/check-db-connection.sh
```

It loads `.env`, avoids printing passwords, uses `psql`/`pg_isready` when available, and otherwise falls back to a TCP port check.

## Build and tests

```bash
mvn clean verify
```

`mvn clean verify` compiles the project, runs the automated tests, and packages the executable JAR. Tests use H2 in PostgreSQL compatibility mode and do not require PostgreSQL, Docker, or other external services.

The functional baseline was validated with `mvn clean verify`: 27 tests run, 0 failures, 0 errors, and 0 skipped tests.

## Run the packaged JAR

```bash
cp .env.example .env
# Set DB_PASSWORD.
set -a; . ./.env; set +a
java -jar target/identity-reconciliation-engine-0.1.0-SNAPSHOT.jar
```

Alternatively:

```bash
./scripts/run-app.sh --jar
```

Use Java 21 or newer to run the packaged JAR.

## REST API

Base URL: `http://localhost:8080/api`, or the port configured by `SERVER_PORT`.

### Register a synthetic data source

```bash
curl -X POST http://localhost:8080/api/sources \
  -H 'Content-Type: application/json' \
  -d '{"sourceCode":"CRM","name":"CRM System"}'
```

### Register an identity record

A duplicate `externalIdentifier` in the same source returns HTTP `409 Conflict`.

```bash
curl -X POST http://localhost:8080/api/sources/CRM/records \
  -H 'Content-Type: application/json' \
  -d '{
    "externalIdentifier":"CRM-1001",
    "displayName":"Alicia Example",
    "attributes":{"segment":"retail"},
    "verifiedReferences":[
      {"referenceType":"NATIONAL_ID","namespace":"GLOBAL","value":"ID-1001"},
      {"referenceType":"EMAIL","namespace":"GLOBAL","value":"alicia.example@test.local"}
    ]
  }'
```

### List records, reconcile, and inspect clusters

```bash
curl http://localhost:8080/api/records
curl -X POST http://localhost:8080/api/reconciliations
curl http://localhost:8080/api/clusters
curl http://localhost:8080/api/clusters/{clusterId}
```

## Database validation

When `psql` is installed, the same environment configuration can be used to inspect the database:

```bash
set -a; . ./.env; set +a
export PGPASSWORD="$DB_PASSWORD"
psql "host=localhost port=${DB_PORT:-5433} dbname=${DB_NAME:-identity_engine} user=${DB_USER:-identity_user}" \
  -v ON_ERROR_STOP=1
```

Useful queries:

```sql
SELECT source_code, name, created_at
FROM data_sources
ORDER BY source_code;

SELECT r.external_identifier, r.display_name, s.source_code
FROM identity_records r
JOIN data_sources s ON s.id = r.source_id
ORDER BY s.source_code, r.external_identifier;

SELECT id, created_at, record_count, matched_record_count, cluster_count
FROM reconciliation_runs
ORDER BY created_at DESC;

SELECT c.id AS cluster_id, c.cluster_key, r.external_identifier, s.source_code
FROM identity_clusters c
JOIN cluster_members cm ON cm.cluster_id = c.id
JOIN identity_records r ON r.id = cm.record_id
JOIN data_sources s ON s.id = r.source_id
ORDER BY c.id, s.source_code, r.external_identifier;

SELECT namespace, reference_type, reference_value, rule
FROM cluster_evidence;
```

## Troubleshooting

### `FATAL: password authentication failed for user "identity_user"`

The application connected to PostgreSQL with a password that does not match the configured user for that instance.

Check the following:

- `DB_PASSWORD` in `.env` matches the real password for `DB_USER`.
- `DB_URL`, `DB_PORT`, and `DB_NAME` point to the intended PostgreSQL instance and not to another database listening on the same port.
- With Docker Compose, `POSTGRES_PASSWORD`/`DB_PASSWORD` applies when initializing a new volume. If the volume already exists, the database user password does not change automatically.
- Do not delete volumes or existing data. Inspect the container, volume, and existing credentials before changing anything.

Quick check without exposing secrets:

```bash
./scripts/check-db-connection.sh
```

### `The server requested SCRAM-based authentication, but no password was provided`

`DB_PASSWORD` did not reach the application. Use `./scripts/run-app.sh`, or export the variables before starting the application.

### `Connection refused` or incorrect port

- Confirm PostgreSQL is listening on `DB_PORT`.
- On Linux/macOS, inspect the port with:
  ```bash
  ss -ltnp | grep 5433
  # or
  lsof -nP -iTCP:5433 -sTCP:LISTEN
  ```
- Confirm that `DB_URL` uses the correct host and port.

### Port 5433 is already in use

Use the existing PostgreSQL instance by adjusting `.env`, or change `DB_PORT` and `DB_URL` for the optional local Compose stack.

### Wrong Java version when running the JAR

The project targets Java 21. If `UnsupportedClassVersionError` appears, run the JAR with Java 21 or newer and set `JAVA_HOME` to a JDK 21 installation.

### Docker daemon unavailable

Docker is not required. Use native PostgreSQL as described in **Option A**.

## Repository hygiene

- `.env` is ignored by Git and must not be committed.
- `.env.example` contains placeholders only.
- Build artifacts, logs, local IDE files, credentials, and database volumes are excluded from Git.
- Use only synthetic demo data. Do not commit real credentials, customer data, or private keys.

## Scope

This is the pre-RCS v2 functional baseline. It intentionally excludes distributed synchronization, advanced conflict resolution, incremental recalculation, concurrency control, large-scale simulations, API security, and a user interface. Reconciliation runs on demand and rebuilds the persisted run, clusters, and evidence for the current record set. Schema creation is performed at startup with `CREATE TABLE IF NOT EXISTS` statements to support plain JDBC persistence.
