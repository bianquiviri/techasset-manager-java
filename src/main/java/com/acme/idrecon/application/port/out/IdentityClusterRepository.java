package com.acme.idrecon.application.port.out;

import com.acme.idrecon.domain.model.IdentityCluster;
import com.acme.idrecon.domain.model.MatchEvidence;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IdentityClusterRepository {
    record ReconciliationRunSnapshot(
            UUID runId,
            Instant createdAt,
            int recordCount,
            int matchedRecordCount,
            int clusterCount,
            List<IdentityCluster> clusters
    ) {}

    record ClusterDetails(IdentityCluster cluster, List<ClusterMemberRecord> members, List<MatchEvidence> evidence) {}

    record ClusterMemberRecord(UUID recordId, UUID sourceId, String sourceCode, String externalIdentifier, String displayName) {}

    ReconciliationRunSnapshot saveRun(ReconciliationRunSnapshot snapshot);

    Optional<ReconciliationRunSnapshot> findLatestRun();

    Optional<ClusterDetails> findClusterDetails(UUID clusterId);
}
