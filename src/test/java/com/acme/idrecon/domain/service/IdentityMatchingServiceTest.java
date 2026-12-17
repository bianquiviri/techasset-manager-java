package com.acme.idrecon.domain.service;

import com.acme.idrecon.domain.model.IdentityCluster;
import com.acme.idrecon.domain.model.IdentityRecord;
import com.acme.idrecon.domain.model.MatchEvidence;
import com.acme.idrecon.domain.model.VerifiedReference;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class IdentityMatchingServiceTest {

    private final IdentityMatchingService service = new IdentityMatchingService();
    private final Instant now = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void matchesRecordsWithSameVerifiedReferenceInSameNamespace() {
        UUID sourceA = UUID.randomUUID();
        UUID sourceB = UUID.randomUUID();
        IdentityRecord a = IdentityRecord.create(UUID.randomUUID(), sourceA, "A-1", "Alice", Map.of(),
                Set.of(VerifiedReference.verified("NATIONAL_ID", "GLOBAL", "ID-1001")), now);
        IdentityRecord b = IdentityRecord.create(UUID.randomUUID(), sourceB, "B-1", "Alicia", Map.of(),
                Set.of(VerifiedReference.verified("NATIONAL_ID", "GLOBAL", "ID-1001")), now);

        List<IdentityCluster> clusters = service.reconcile(List.of(a, b), now);

        assertEquals(1, clusters.size());
        IdentityCluster cluster = clusters.get(0);
        assertEquals(2, cluster.getMemberRecordIds().size());
        assertTrue(cluster.getMemberRecordIds().contains(a.getId()));
        assertTrue(cluster.getMemberRecordIds().contains(b.getId()));
        assertEquals(1, cluster.getEvidence().size());
        MatchEvidence evidence = cluster.getEvidence().get(0);
        assertEquals("GLOBAL", evidence.namespace().value());
        assertEquals("NATIONAL_ID", evidence.referenceType().value());
        assertEquals("ID-1001", evidence.referenceValue());
        assertEquals(MatchEvidence.RULE_EXACT_VERIFIED_REFERENCE, evidence.rule());
    }

    @Test
    void doesNotMatchWhenNamespaceDiffers() {
        IdentityRecord a = IdentityRecord.create(UUID.randomUUID(), UUID.randomUUID(), "A-1", "Alice", Map.of(),
                Set.of(VerifiedReference.verified("NATIONAL_ID", "GLOBAL", "ID-1001")), now);
        IdentityRecord b = IdentityRecord.create(UUID.randomUUID(), UUID.randomUUID(), "B-1", "Bob", Map.of(),
                Set.of(VerifiedReference.verified("NATIONAL_ID", "OTHER", "ID-1001")), now);

        List<IdentityCluster> clusters = service.reconcile(List.of(a, b), now);

        assertEquals(2, clusters.size());
        assertTrue(clusters.stream().allMatch(c -> c.getMemberRecordIds().size() == 1));
        assertTrue(clusters.stream().allMatch(c -> c.getEvidence().isEmpty()));
    }

    @Test
    void doesNotMatchOnDifferentValues() {
        IdentityRecord a = IdentityRecord.create(UUID.randomUUID(), UUID.randomUUID(), "A-1", "Alice", Map.of(),
                Set.of(VerifiedReference.verified("NATIONAL_ID", "GLOBAL", "ID-1001")), now);
        IdentityRecord b = IdentityRecord.create(UUID.randomUUID(), UUID.randomUUID(), "B-1", "Bob", Map.of(),
                Set.of(VerifiedReference.verified("NATIONAL_ID", "GLOBAL", "ID-9999")), now);

        List<IdentityCluster> clusters = service.reconcile(List.of(a, b), now);

        assertEquals(2, clusters.size());
        assertTrue(clusters.stream().allMatch(c -> c.getEvidence().isEmpty()));
    }

    @Test
    void buildsTransitiveClusters() {
        IdentityRecord a = IdentityRecord.create(UUID.randomUUID(), UUID.randomUUID(), "A-1", "Alice", Map.of(),
                Set.of(VerifiedReference.verified("NATIONAL_ID", "GLOBAL", "ID-1")), now);
        IdentityRecord b = IdentityRecord.create(UUID.randomUUID(), UUID.randomUUID(), "B-1", "Alice B", Map.of(),
                Set.of(VerifiedReference.verified("NATIONAL_ID", "GLOBAL", "ID-1"),
                        VerifiedReference.verified("EMAIL", "GLOBAL", "alice@test.local")), now);
        IdentityRecord c = IdentityRecord.create(UUID.randomUUID(), UUID.randomUUID(), "C-1", "Alice C", Map.of(),
                Set.of(VerifiedReference.verified("EMAIL", "GLOBAL", "alice@test.local")), now);

        List<IdentityCluster> clusters = service.reconcile(List.of(a, b, c), now);

        assertEquals(1, clusters.size());
        IdentityCluster cluster = clusters.get(0);
        assertEquals(3, cluster.getMemberRecordIds().size());
        assertEquals(2, cluster.getEvidence().size());
    }

    @Test
    void singletonClusterHasNoEvidence() {
        IdentityRecord a = IdentityRecord.create(UUID.randomUUID(), UUID.randomUUID(), "A-1", "Solo", Map.of(), Set.of(), now);

        List<IdentityCluster> clusters = service.reconcile(List.of(a), now);

        assertEquals(1, clusters.size());
        assertEquals(1, clusters.get(0).getMemberRecordIds().size());
        assertTrue(clusters.get(0).getEvidence().isEmpty());
    }

    @Test
    void isDeterministic() {
        UUID id1 = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID id2 = UUID.fromString("00000000-0000-0000-0000-000000000002");
        IdentityRecord a = new IdentityRecord(id1, UUID.randomUUID(), new com.acme.idrecon.domain.model.ExternalIdentifier("A-1"),
                "Alice", Map.of(), Set.of(VerifiedReference.verified("NATIONAL_ID", "GLOBAL", "ID-1")), now);
        IdentityRecord b = new IdentityRecord(id2, UUID.randomUUID(), new com.acme.idrecon.domain.model.ExternalIdentifier("B-1"),
                "Bob", Map.of(), Set.of(VerifiedReference.verified("NATIONAL_ID", "GLOBAL", "ID-1")), now);

        List<IdentityCluster> first = service.reconcile(List.of(b, a), now);
        List<IdentityCluster> second = service.reconcile(List.of(a, b), now);

        assertEquals(first.get(0).getClusterKey(), second.get(0).getClusterKey());
        assertEquals(first.get(0).getMemberRecordIds(), second.get(0).getMemberRecordIds());
        assertEquals(first.get(0).getId(), second.get(0).getId());
    }
}
