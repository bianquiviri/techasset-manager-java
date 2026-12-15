package dev.josebianco.techasset.asset.application;

import dev.josebianco.techasset.asset.domain.AssetStatus;

import java.util.UUID;

/**
 * Commands for asset create/update operations.
 */
public final class AssetCommand {
    private AssetCommand() {
    }

    public record CreateAsset(
            String assetTag,
            String name,
            String type,
            AssetStatus status,
            String serialNumber,
            String assignedTo,
            String notes
    ) {
    }

    public record UpdateAsset(
            UUID id,
            String assetTag,
            String name,
            String type,
            AssetStatus status,
            String serialNumber,
            String assignedTo,
            String notes
    ) {
    }
}
