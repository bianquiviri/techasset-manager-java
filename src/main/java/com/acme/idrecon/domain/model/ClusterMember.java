package com.acme.idrecon.domain.model;

import java.util.Objects;
import java.util.UUID;

public record ClusterMember(UUID recordId, UUID sourceId, String sourceCode, String externalIdentifier, String displayName) {
    public ClusterMember {
        Objects.requireNonNull(recordId, "recordId is required");
        Objects.requireNonNull(sourceId, "sourceId is required");
        Objects.requireNonNull(sourceCode, "sourceCode is required");
        Objects.requireNonNull(externalIdentifier, "externalIdentifier is required");
        Objects.requireNonNull(displayName, "displayName is required");
    }
}
