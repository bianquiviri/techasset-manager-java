# Contract index

## Asset (JAVA-001 / proposed for JAVA-002 backend alignment)

Status: **proposed by Lead (opencode:fbb9d2b7, 2026-12-15)**. Backend agent (HP Omen) must confirm or adjust before persistence implementation.

- Port: `dev.josebianco.techasset.asset.application.AssetService`
  - `List<AssetRecord> list(String query)`
  - `Optional<AssetRecord> getById(UUID id)`
  - `AssetRecord create(AssetCommand.CreateAsset command)`
  - `AssetRecord update(AssetCommand.UpdateAsset command)`
- DTO: `dev.josebianco.techasset.asset.domain.AssetRecord` (id, assetTag, name, type, status, serialNumber, assignedTo, notes, createdAt, updatedAt)
- Commands: `AssetCommand.CreateAsset`, `AssetCommand.UpdateAsset`
- Errors: `AssetValidationException` (400/validation), `AssetNotFoundException` (not found)
- Enum: `AssetStatus` (`AVAILABLE`, `ASSIGNED`, `MAINTENANCE`, `RETIRED`)

Rules: UI consumes `AssetService` + DTOs only; no JPA entities/repositories in UI. Infrastructure adapters implement the port.

Source of truth: `src/main/java/dev/josebianco/techasset/asset/`.
