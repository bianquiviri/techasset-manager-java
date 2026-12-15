package com.bianquiviri.techasset.application.asset.port;

import com.bianquiviri.techasset.domain.asset.Asset;
import java.util.List;
import java.util.Optional;

public interface AssetRepositoryPort {
    Asset save(Asset asset);
    Optional<Asset> findById(Long id);
    Optional<Asset> findByAssetTag(String assetTag);
    List<Asset> findAll(String query);
    boolean existsByAssetTag(String assetTag);
}
