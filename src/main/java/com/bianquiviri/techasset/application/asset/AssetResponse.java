package com.bianquiviri.techasset.application.asset;

import com.bianquiviri.techasset.domain.asset.AssetStatus;
import java.time.LocalDate;

public record AssetResponse(
        Long id,
        String assetTag,
        String name,
        String category,
        String serialNumber,
        AssetStatus status,
        LocalDate purchaseDate,
        String notes,
        Long version
) {}
