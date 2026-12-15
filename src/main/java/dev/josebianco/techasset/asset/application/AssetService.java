package dev.josebianco.techasset.asset.application;

import dev.josebianco.techasset.asset.domain.AssetRecord;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Application port for asset use cases. UI and adapters depend on this interface.
 */
public interface AssetService {
    List<AssetRecord> list(String query);

    Optional<AssetRecord> getById(UUID id);

    AssetRecord create(AssetCommand.CreateAsset command);

    AssetRecord update(AssetCommand.UpdateAsset command);
}
