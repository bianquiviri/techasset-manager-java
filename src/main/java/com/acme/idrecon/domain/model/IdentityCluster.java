package com.acme.idrecon.domain.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class IdentityCluster {

    private final UUID id;
    private final String clusterKey;
    private final List<UUID> memberRecordIds;
    private final List<MatchEvidence> evidence;
    private final Instant createdAt;

    public IdentityCluster(UUID id, String clusterKey, List<UUID> memberRecordIds, List<MatchEvidence> evidence, Instant createdAt) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.clusterKey = Objects.requireNonNull(clusterKey, "clusterKey is required");
        this.memberRecordIds = memberRecordIds.stream().distinct().sorted().toList();
        if (this.memberRecordIds.isEmpty()) {
            throw new IllegalArgumentException("cluster must contain at least one member");
        }
        this.evidence = evidence.stream()
                .sorted(Comparator
                        .comparing((MatchEvidence e) -> e.namespace().value())
                        .thenComparing(e -> e.referenceType().value())
                        .thenComparing(MatchEvidence::referenceValue)
                        .thenComparing(e -> e.leftRecordId().toString())
                        .thenComparing(e -> e.rightRecordId().toString()))
                .toList();
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
    }

    public UUID getId() {
        return id;
    }

    public String getClusterKey() {
        return clusterKey;
    }

    public List<UUID> getMemberRecordIds() {
        return memberRecordIds;
    }

    public List<MatchEvidence> getEvidence() {
        return evidence;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
