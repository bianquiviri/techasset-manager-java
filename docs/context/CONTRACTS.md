# Contract index

## Asset (canonical, Lead + backend alignment 2026-12-15)

Status: **canonical for M0/M1 integration**. Backend agent (HP Omen, `opencode:5ba7ba7a`) delivered this slice in PR #78; Lead aligned the Vaadin UI in the M0 integration follow-up.

- Application service: `com.bianquiviri.techasset.application.asset.AssetService`
  - `AssetResponse create(AssetCommand command)`
  - `AssetResponse update(Long id, AssetCommand command)`
  - `AssetResponse changeStatus(Long id, AssetStatus targetStatus)`
  - `AssetResponse getById(Long id)`
  - `List<AssetResponse> list(String query)`
- DTO/commands:
  - `com.bianquiviri.techasset.application.asset.AssetResponse` (Long id, assetTag, name, category, serialNumber, status, purchaseDate, notes, version)
  - `com.bianquiviri.techasset.application.asset.AssetCommand` (assetTag, name, category, serialNumber, purchaseDate, notes)
- Domain lifecycle/status:
  - `com.bianquiviri.techasset.domain.asset.AssetStatus` (`AVAILABLE`, `ASSIGNED`, `IN_MAINTENANCE`, `RETIRED`) with explicit transition rules in `Asset`.
  - `AssetNotFoundException`, `AssetTagAlreadyExistsException`, `DomainValidationException` (base `DomainException`).
- Persistence: `AssetRepositoryPort` implemented by JPA adapter; Flyway owns `V1__init_asset_schema.sql`; Hibernate validates; H2 (PostgreSQL mode) default for local/tests, `application-postgres.yml` profile for PostgreSQL.

Rules:
- UI consumes the application service/DTOs only; no JPA entities, repositories or domain mutation from UI.
- Asset tag is stable identity on update; lifecycle changes go through `changeStatus` with transition validation.
- The earlier duplicate `dev.josebianco.techasset.asset.*` contract and `InMemoryAssetService` from PR #77 are removed; the `dev.josebianco.techasset.ui.*` package is the only UI root.
- Backend owns `com.bianquiviri.techasset.domain/**`, `application/**`, `infrastructure/persistence/**`, `db/migration/**`; Lead/Frontend owns UI/docs.

Source of truth: `src/main/java/com/bianquiviri/techasset/` and `src/main/java/dev/josebianco/techasset/ui/`.
