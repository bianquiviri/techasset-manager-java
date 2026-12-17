package com.acme.idrecon.domain.model;

import com.acme.idrecon.domain.exception.ValidationException;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class IdentityRecord {

    private final UUID id;
    private final UUID sourceId;
    private final ExternalIdentifier externalIdentifier;
    private final String displayName;
    private final Map<String, String> attributes;
    private final Set<VerifiedReference> verifiedReferences;
    private final Instant createdAt;

    public IdentityRecord(
            UUID id,
            UUID sourceId,
            ExternalIdentifier externalIdentifier,
            String displayName,
            Map<String, String> attributes,
            Set<VerifiedReference> verifiedReferences,
            Instant createdAt
    ) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.sourceId = Objects.requireNonNull(sourceId, "sourceId is required");
        this.externalIdentifier = Objects.requireNonNull(externalIdentifier, "externalIdentifier is required");
        if (displayName == null || displayName.isBlank()) {
            throw new ValidationException("displayName is required");
        }
        this.displayName = displayName.trim();
        if (this.displayName.length() > 255) {
            throw new ValidationException("displayName must be at most 255 characters");
        }
        this.attributes = sanitizeAttributes(attributes);
        this.verifiedReferences = sanitizeReferences(verifiedReferences);
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
    }

    public static IdentityRecord create(
            UUID id,
            UUID sourceId,
            String externalIdentifier,
            String displayName,
            Map<String, String> attributes,
            Set<VerifiedReference> verifiedReferences,
            Instant createdAt
    ) {
        return new IdentityRecord(id, sourceId, ExternalIdentifier.of(externalIdentifier), displayName, attributes, verifiedReferences, createdAt);
    }

    private static Map<String, String> sanitizeAttributes(Map<String, String> attributes) {
        if (attributes == null || attributes.isEmpty()) {
            return Map.of();
        }
        Map<String, String> copy = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : attributes.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();
            if (key == null || key.isBlank()) {
                throw new ValidationException("attribute key must not be blank");
            }
            if (value == null) {
                throw new ValidationException("attribute value must not be null for key '" + key + "'");
            }
            copy.put(key.trim(), value.trim());
        }
        return Collections.unmodifiableMap(copy);
    }

    private static Set<VerifiedReference> sanitizeReferences(Set<VerifiedReference> verifiedReferences) {
        if (verifiedReferences == null || verifiedReferences.isEmpty()) {
            return Set.of();
        }
        Set<VerifiedReference> copy = new LinkedHashSet<>();
        for (VerifiedReference reference : verifiedReferences) {
            if (reference == null) {
                throw new ValidationException("verified reference must not be null");
            }
            copy.add(reference);
        }
        return Collections.unmodifiableSet(copy);
    }

    public UUID getId() {
        return id;
    }

    public UUID getSourceId() {
        return sourceId;
    }

    public ExternalIdentifier getExternalIdentifier() {
        return externalIdentifier;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Map<String, String> getAttributes() {
        return attributes;
    }

    public Set<VerifiedReference> getVerifiedReferences() {
        return verifiedReferences;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
