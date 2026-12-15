# ADR 0002 — MVP baseline and shared contracts

- Status: proposed (Lead), pending backend confirmation
- Date: 2026-12-15
- Related: #1 JAVA-001, #2 JAVA-002 (contract definition)

## Context

The repository had no executable application. The immediate objective is a genuinely functional starting repository for RCS V2 evaluation with Vaadin UI and a backend-ready architecture.

## Decision

- Baseline: Java 21, Spring Boot 3.5.16, Vaadin 24.8.17, Maven (wrapper configured). Versions pinned in `pom.xml`; Java enforced via Maven Enforcer.
- Architecture: modular monolith, package-by-feature (`asset/domain`, `asset/application`, `asset/infrastructure`, `ui/*`). UI depends on application ports/DTOs only.
- Shared contract (Lead proposal, to align with backend):
  - `AssetService` port: `list(query)`, `getById(id)`, `create(command)`, `update(command)`.
  - DTO: `AssetRecord(UUID id, assetTag, name, type, AssetStatus, serialNumber, assignedTo, notes, createdAt, updatedAt)`.
  - Commands: `CreateAsset`, `UpdateAsset`.
  - Errors: `AssetValidationException`, `AssetNotFoundException`.
  - Enum: `AssetStatus { AVAILABLE, ASSIGNED, MAINTENANCE, RETIRED }`.
- MVP implementation uses `InMemoryAssetService` as a temporary adapter implementing the port so the Vaadin flow is functional before JPA/Flyway/PostgreSQL land.
- Persistence is intentionally not enabled in this slice (datasource autoconfig excluded) to keep the baseline runnable without secrets/DB; next backend slice replaces adapter with JPA + Flyway + PostgreSQL.

## Consequences

- Frontend can deliver real list/create/edit behavior now against a stable port.
- Backend can swap in persistence by implementing `AssetService` without UI changes.
- Risk: contract drift if backend agent changes names/types; mitigated by Concord coordination and contract doc update.

## Verification

- `mvn -B -ntp test` passes (service unit tests + Spring context smoke test).
