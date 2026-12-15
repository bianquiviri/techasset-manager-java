package dev.josebianco.techasset.asset.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Application-facing asset read model (DTO). This is the shared contract used by UI and adapters.
 */
public record AssetRecord(
        UUID id,
        String assetTag,
        String name,
        String type,
        AssetStatus status,
        String serialNumber,
        String assignedTo,
        String notes,
        Instant createdAt,
        Instant updatedAt
) {
    public AssetRecord {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(assetTag, "assetTag");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
