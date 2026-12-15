package com.bianquiviri.techasset.domain.asset;

import com.bianquiviri.techasset.domain.shared.DomainException;

public class AssetTagAlreadyExistsException extends DomainException {
    public AssetTagAlreadyExistsException(String assetTag) {
        super("Asset tag already exists: " + assetTag);
    }
}
