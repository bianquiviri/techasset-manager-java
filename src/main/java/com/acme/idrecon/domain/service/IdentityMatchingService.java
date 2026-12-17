package com.acme.idrecon.domain.service;

import com.acme.idrecon.domain.model.IdentityCluster;
import com.acme.idrecon.domain.model.IdentityRecord;
import com.acme.idrecon.domain.model.MatchEvidence;
import com.acme.idrecon.domain.model.VerifiedReference;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public class IdentityMatchingService {

    public List<IdentityCluster> reconcile(List<IdentityRecord> records, Instant createdAt) {
        Objects.requireNonNull(records, "records is required");
        Objects.requireNonNull(createdAt, "createdAt is required");

        List<IdentityRecord> sorted = records.stream()
                .sorted(Comparator.comparing(IdentityRecord::getId))
                .toList();

        Map<UUID, Set<UUID>> adjacency = new HashMap<>();
        Map<String, MatchEvidence> evidenceByKey = new LinkedHashMap<>();
        for (IdentityRecord record : sorted) {
            adjacency.computeIfAbsent(record.getId(), ignored -> new HashSet<>());
        }

        Map<String, List<IdentityRecord>> byReference = new HashMap<>();
        for (IdentityRecord record : sorted) {
            for (VerifiedReference reference : record.getVerifiedReferences()) {
                if (!reference.verified()) {
                    continue;
                }
                byReference.computeIfAbsent(reference.normalizedMatchKey(), ignored -> new ArrayList<>()).add(record);
            }
        }

        for (Map.Entry<String, List<IdentityRecord>> entry : byReference.entrySet()) {
            List<IdentityRecord> group = entry.getValue();
            if (group.size() < 2) {
                continue;
            }
            for (int i = 0; i < group.size(); i++) {
                IdentityRecord left = group.get(i);
                for (int j = i + 1; j < group.size(); j++) {
                    IdentityRecord right = group.get(j);
                    adjacency.get(left.getId()).add(right.getId());
                    adjacency.get(right.getId()).add(left.getId());
                    VerifiedReference reference = left.getVerifiedReferences().stream()
                            .filter(r -> r.normalizedMatchKey().equals(entry.getKey()))
                            .findFirst()
                            .orElseThrow();
                    MatchEvidence evidence = MatchEvidence.exactVerified(left.getId(), right.getId(), reference);
                    evidenceByKey.putIfAbsent(evidenceKey(evidence), evidence);
                }
            }
        }

        List<IdentityCluster> clusters = new ArrayList<>();
        Set<UUID> visited = new HashSet<>();
        for (IdentityRecord record : sorted) {
            if (visited.contains(record.getId())) {
                continue;
            }
            List<UUID> component = new ArrayList<>();
            dfs(record.getId(), adjacency, visited, component);
            component.sort(Comparator.naturalOrder());
            List<MatchEvidence> componentEvidence = evidenceByKey.values().stream()
                    .filter(e -> component.contains(e.leftRecordId()) && component.contains(e.rightRecordId()))
                    .toList();
            clusters.add(new IdentityCluster(deterministicClusterId(component), clusterKey(component), component, componentEvidence, createdAt));
        }

        clusters.sort(Comparator
                .comparing((IdentityCluster c) -> c.getMemberRecordIds().size())
                .reversed()
                .thenComparing(IdentityCluster::getClusterKey));
        return clusters;
    }

    private static void dfs(UUID current, Map<UUID, Set<UUID>> adjacency, Set<UUID> visited, List<UUID> component) {
        if (!visited.add(current)) {
            return;
        }
        component.add(current);
        for (UUID neighbor : adjacency.getOrDefault(current, Set.of())) {
            dfs(neighbor, adjacency, visited, component);
        }
    }

    private static String evidenceKey(MatchEvidence evidence) {
        return evidence.leftRecordId() + "|" + evidence.rightRecordId() + "|" + evidence.namespace().value() + "|"
                + evidence.referenceType().value() + "|" + evidence.referenceValue() + "|" + evidence.rule();
    }

    private static String clusterKey(List<UUID> memberIds) {
        return memberIds.stream().map(UUID::toString).reduce((a, b) -> a + "," + b).orElse("");
    }

    private static UUID deterministicClusterId(List<UUID> memberIds) {
        return UUID.nameUUIDFromBytes(clusterKey(memberIds).getBytes(StandardCharsets.UTF_8));
    }
}
