package com.bianquiviri.techasset.domain.asset;

import com.bianquiviri.techasset.domain.shared.DomainValidationException;
import java.time.LocalDate;
import java.util.Objects;

public class Asset {
    private final Long id;
    private final String assetTag;
    private String name;
    private String category;
    private String serialNumber;
    private AssetStatus status;
    private LocalDate purchaseDate;
    private String notes;
    private final Long version;

    public Asset(Long id,
                 String assetTag,
                 String name,
                 String category,
                 String serialNumber,
                 AssetStatus status,
                 LocalDate purchaseDate,
                 String notes,
                 Long version) {
        this.id = id;
        this.assetTag = normalizeRequired(assetTag, "assetTag");
        this.name = normalizeRequired(name, "name");
        this.category = normalizeRequired(category, "category");
        this.serialNumber = normalizeOptional(serialNumber);
        this.status = Objects.requireNonNull(status, "status is required");
        this.purchaseDate = purchaseDate;
        this.notes = normalizeOptional(notes);
        this.version = version;
        validateBusinessRules();
    }

    public static Asset newAsset(String assetTag,
                                 String name,
                                 String category,
                                 String serialNumber,
                                 LocalDate purchaseDate,
                                 String notes) {
        return new Asset(null, assetTag, name, category, serialNumber, AssetStatus.AVAILABLE, purchaseDate, notes, null);
    }

    public void rename(String newName) {
        this.name = normalizeRequired(newName, "name");
    }

    public void recategorize(String newCategory) {
        this.category = normalizeRequired(newCategory, "category");
    }

    public void updateDetails(String name, String category, String serialNumber, LocalDate purchaseDate, String notes) {
        ensureNotRetired("update");
        this.name = normalizeRequired(name, "name");
        this.category = normalizeRequired(category, "category");
        this.serialNumber = normalizeOptional(serialNumber);
        this.purchaseDate = purchaseDate;
        this.notes = normalizeOptional(notes);
        validateBusinessRules();
    }

    public void assign() {
        transitionTo(AssetStatus.ASSIGNED);
    }

    public void markAvailable() {
        transitionTo(AssetStatus.AVAILABLE);
    }

    public void sendToMaintenance() {
        transitionTo(AssetStatus.IN_MAINTENANCE);
    }

    public void retire() {
        transitionTo(AssetStatus.RETIRED);
    }

    private void transitionTo(AssetStatus target) {
        if (!status.canTransitionTo(target)) {
            throw new DomainValidationException("Invalid asset status transition: " + status + " -> " + target);
        }
        this.status = target;
    }

    private void ensureNotRetired(String action) {
        if (status == AssetStatus.RETIRED) {
            throw new DomainValidationException("Retired asset cannot be modified (" + action + ")");
        }
    }

    private void validateBusinessRules() {
        if (assetTag.length() > 50) throw new DomainValidationException("assetTag must be <= 50 characters");
        if (name.length() > 120) throw new DomainValidationException("name must be <= 120 characters");
        if (category.length() > 80) throw new DomainValidationException("category must be <= 80 characters");
        if (serialNumber != null && serialNumber.length() > 120) {
            throw new DomainValidationException("serialNumber must be <= 120 characters");
        }
        if (notes != null && notes.length() > 1000) {
            throw new DomainValidationException("notes must be <= 1000 characters");
        }
        if (purchaseDate != null && purchaseDate.isAfter(LocalDate.now().plusDays(1))) {
            throw new DomainValidationException("purchaseDate cannot be in the future");
        }
    }

    private static String normalizeRequired(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new DomainValidationException(field + " is required");
        }
        return value.trim();
    }

    private static String normalizeOptional(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public Long getId() { return id; }
    public String getAssetTag() { return assetTag; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getSerialNumber() { return serialNumber; }
    public AssetStatus getStatus() { return status; }
    public LocalDate getPurchaseDate() { return purchaseDate; }
    public String getNotes() { return notes; }
    public Long getVersion() { return version; }
}
