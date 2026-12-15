package com.bianquiviri.techasset.application.asset;

import com.bianquiviri.techasset.application.asset.port.AssetRepositoryPort;
import com.bianquiviri.techasset.domain.asset.Asset;
import com.bianquiviri.techasset.domain.asset.AssetNotFoundException;
import com.bianquiviri.techasset.domain.asset.AssetStatus;
import com.bianquiviri.techasset.domain.asset.AssetTagAlreadyExistsException;
import com.bianquiviri.techasset.domain.shared.DomainValidationException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
public class AssetService {

    private final AssetRepositoryPort repository;

    public AssetService(AssetRepositoryPort repository) {
        this.repository = repository;
    }

    @Transactional
    public AssetResponse create(@jakarta.validation.Valid AssetCommand command) {
        String normalizedTag = command.assetTag().trim();
        if (repository.existsByAssetTag(normalizedTag)) {
            throw new AssetTagAlreadyExistsException(normalizedTag);
        }
        Asset asset = Asset.newAsset(
                normalizedTag,
                command.name(),
                command.category(),
                command.serialNumber(),
                command.purchaseDate(),
                command.notes()
        );
        return toResponse(repository.save(asset));
    }

    @Transactional
    public AssetResponse update(Long id, @jakarta.validation.Valid AssetCommand command) {
        Asset existing = repository.findById(id).orElseThrow(() -> new AssetNotFoundException(id));
        String normalizedTag = command.assetTag().trim();
        if (!existing.getAssetTag().equalsIgnoreCase(normalizedTag) && repository.existsByAssetTag(normalizedTag)) {
            throw new AssetTagAlreadyExistsException(normalizedTag);
        }
        if (!existing.getAssetTag().equals(normalizedTag)) {
            // tag change not supported in MVP to keep audit/simple identity stable
            throw new DomainValidationException("assetTag cannot be changed");
        }
        existing.updateDetails(command.name(), command.category(), command.serialNumber(), command.purchaseDate(), command.notes());
        return toResponse(repository.save(existing));
    }

    @Transactional
    public AssetResponse changeStatus(Long id, AssetStatus targetStatus) {
        if (targetStatus == null) {
            throw new DomainValidationException("targetStatus is required");
        }
        Asset asset = repository.findById(id).orElseThrow(() -> new AssetNotFoundException(id));
        switch (targetStatus) {
            case AVAILABLE -> asset.markAvailable();
            case ASSIGNED -> asset.assign();
            case IN_MAINTENANCE -> asset.sendToMaintenance();
            case RETIRED -> asset.retire();
        }
        return toResponse(repository.save(asset));
    }

    @Transactional(readOnly = true)
    public AssetResponse getById(Long id) {
        return repository.findById(id).map(this::toResponse).orElseThrow(() -> new AssetNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<AssetResponse> list(String query) {
        return repository.findAll(query).stream().map(this::toResponse).toList();
    }

    private AssetResponse toResponse(Asset asset) {
        return new AssetResponse(
                asset.getId(),
                asset.getAssetTag(),
                asset.getName(),
                asset.getCategory(),
                asset.getSerialNumber(),
                asset.getStatus(),
                asset.getPurchaseDate(),
                asset.getNotes(),
                asset.getVersion()
        );
    }
}
