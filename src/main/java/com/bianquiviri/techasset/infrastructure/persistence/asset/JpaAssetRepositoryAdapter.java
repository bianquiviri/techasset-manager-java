package com.bianquiviri.techasset.infrastructure.persistence.asset;

import com.bianquiviri.techasset.application.asset.port.AssetRepositoryPort;
import com.bianquiviri.techasset.domain.asset.Asset;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaAssetRepositoryAdapter implements AssetRepositoryPort {

    private final SpringDataAssetRepository jpa;

    public JpaAssetRepositoryAdapter(SpringDataAssetRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Asset save(Asset asset) {
        AssetEntity saved = jpa.save(AssetPersistenceMapper.toEntity(asset));
        return AssetPersistenceMapper.toDomain(saved);
    }

    @Override
    public Optional<Asset> findById(Long id) {
        return jpa.findById(id).map(AssetPersistenceMapper::toDomain);
    }

    @Override
    public Optional<Asset> findByAssetTag(String assetTag) {
        return jpa.findByAssetTagIgnoreCase(assetTag).map(AssetPersistenceMapper::toDomain);
    }

    @Override
    public List<Asset> findAll(String query) {
        return jpa.search(query).stream().map(AssetPersistenceMapper::toDomain).toList();
    }

    @Override
    public boolean existsByAssetTag(String assetTag) {
        return jpa.existsByAssetTagIgnoreCase(assetTag);
    }
}
