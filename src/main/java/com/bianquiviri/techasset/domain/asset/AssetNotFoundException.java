package com.bianquiviri.techasset.domain.asset;

import com.bianquiviri.techasset.domain.shared.DomainException;

public class AssetNotFoundException extends DomainException {
    public AssetNotFoundException(Long id) {
        super("Asset not found: " + id);
    }
}
