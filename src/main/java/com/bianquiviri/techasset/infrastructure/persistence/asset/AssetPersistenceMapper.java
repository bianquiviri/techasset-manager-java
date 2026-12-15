package com.bianquiviri.techasset.infrastructure.persistence.asset;

import com.bianquiviri.techasset.domain.asset.Asset;

public final class AssetPersistenceMapper {
    private AssetPersistenceMapper() {}

    public static Asset toDomain(AssetEntity entity) {
        if (entity == null) return null;
        return new Asset(
                entity.getId(),
                entity.getAssetTag(),
                entity.getName(),
                entity.getCategory(),
                entity.getSerialNumber(),
                entity.getStatus(),
                entity.getPurchaseDate(),
                entity.getNotes(),
                entity.getVersion()
        );
    }

    public static AssetEntity toEntity(Asset domain) {
        return new AssetEntity(
                domain.getId(),
                domain.getAssetTag(),
                domain.getName(),
                domain.getCategory(),
                domain.getSerialNumber(),
                domain.getStatus(),
                domain.getPurchaseDate(),
                domain.getNotes(),
                domain.getVersion()
        );
    }
}
