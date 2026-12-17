package com.acme.idrecon.adapters.out.persistence.jdbc;

import com.acme.idrecon.application.port.out.IdentityClusterRepository;
import com.acme.idrecon.domain.model.ExternalIdentifier;
import com.acme.idrecon.domain.model.IdentityCluster;
import com.acme.idrecon.domain.model.IdentityRecord;
import com.acme.idrecon.domain.model.MatchEvidence;
import com.acme.idrecon.domain.model.SourceCode;
import com.acme.idrecon.domain.model.VerifiedReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.sql.Connection;
import java.sql.Statement;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = com.acme.idrecon.bootstrap.IdentityReconciliationApplication.class)
class JdbcPersistenceIntegrationTest {

    @Autowired
    javax.sql.DataSource jdbcDataSource;

    @Autowired
    ObjectMapper objectMapper;

    private JdbcConnectionHolder holder;
    private JdbcTransactionRunner tx;
    private JdbcDataSourceRepository sourceRepo;
    private JdbcIdentityRecordRepository recordRepo;
    private JdbcIdentityClusterRepository clusterRepo;

    @BeforeEach
    void setUp() throws Exception {
        holder = new JdbcConnectionHolder();
        tx = new JdbcTransactionRunner(jdbcDataSource, holder);
        sourceRepo = new JdbcDataSourceRepository(holder);
        recordRepo = new JdbcIdentityRecordRepository(holder, objectMapper);
        clusterRepo = new JdbcIdentityClusterRepository(holder);
        cleanup();
    }

    private void cleanup() throws Exception {
        try (Connection c = jdbcDataSource.getConnection(); Statement st = c.createStatement()) {
            st.execute("DELETE FROM cluster_evidence");
            st.execute("DELETE FROM cluster_members");
            st.execute("DELETE FROM identity_clusters");
            st.execute("DELETE FROM reconciliation_runs");
            st.execute("DELETE FROM identity_references");
            st.execute("DELETE FROM identity_records");
            st.execute("DELETE FROM data_sources");
        }
    }

    @Test
    void savesAndLoadsSourceAndRecord() {
        UUID sourceId = UUID.randomUUID();
        UUID recordId = UUID.randomUUID();
        Instant now = Instant.parse("2026-01-01T00:00:00Z");

        tx.inTransaction(() -> {
            sourceRepo.save(new com.acme.idrecon.domain.model.DataSource(sourceId, SourceCode.of("CRM"), "CRM System", now));
            recordRepo.save(new IdentityRecord(recordId, sourceId, ExternalIdentifier.of("EXT-1"), "Alice",
                    Map.of("country", "UY"), Set.of(VerifiedReference.verified("NATIONAL_ID", "GLOBAL", "ID-1")), now));
            return null;
        });

        tx.inTransaction(() -> {
            com.acme.idrecon.domain.model.DataSource source = sourceRepo.findByCode(SourceCode.of("CRM")).orElseThrow();
            assertEquals("CRM System", source.getName());

            IdentityRecord record = recordRepo.findById(recordId).orElseThrow();
            assertEquals("Alice", record.getDisplayName());
            assertEquals("UY", record.getAttributes().get("country"));
            assertEquals(1, record.getVerifiedReferences().size());
            assertTrue(recordRepo.existsBySourceIdAndExternalIdentifier(sourceId, ExternalIdentifier.of("EXT-1")));
            assertFalse(recordRepo.existsBySourceIdAndExternalIdentifier(sourceId, ExternalIdentifier.of("NOPE")));
            return null;
        });
    }

    @Test
    void duplicateExternalIdentifierFails() {
        UUID sourceId = UUID.randomUUID();
        Instant now = Instant.now();
        tx.inTransaction(() -> {
            sourceRepo.save(new com.acme.idrecon.domain.model.DataSource(sourceId, SourceCode.of("CRM"), "CRM", now));
            recordRepo.save(new IdentityRecord(UUID.randomUUID(), sourceId, ExternalIdentifier.of("EXT-1"), "Alice", Map.of(), Set.of(), now));
            return null;
        });

        PersistenceException ex = assertThrows(PersistenceException.class, () -> tx.inTransaction(() -> {
            recordRepo.save(new IdentityRecord(UUID.randomUUID(), sourceId, ExternalIdentifier.of("EXT-1"), "Alice 2", Map.of(), Set.of(), now));
            return null;
        }));
        assertNotNull(ex.getCause());
    }

    @Test
    void savesAndLoadsReconciliationRunWithEvidence() {
        UUID sourceId = UUID.randomUUID();
        UUID r1 = UUID.randomUUID();
        UUID r2 = UUID.randomUUID();
        Instant now = Instant.parse("2026-01-01T00:00:00Z");

        tx.inTransaction(() -> {
            sourceRepo.save(new com.acme.idrecon.domain.model.DataSource(sourceId, SourceCode.of("CRM"), "CRM", now));
            recordRepo.save(new IdentityRecord(r1, sourceId, ExternalIdentifier.of("A"), "A", Map.of(), Set.of(VerifiedReference.verified("NATIONAL_ID", "GLOBAL", "ID-1")), now));
            recordRepo.save(new IdentityRecord(r2, sourceId, ExternalIdentifier.of("B"), "B", Map.of(), Set.of(VerifiedReference.verified("NATIONAL_ID", "GLOBAL", "ID-1")), now));
            return null;
        });

        IdentityCluster cluster = new IdentityCluster(UUID.randomUUID(), r1 + "," + r2, List.of(r1, r2),
                List.of(MatchEvidence.exactVerified(r1, r2, VerifiedReference.verified("NATIONAL_ID", "GLOBAL", "ID-1"))), now);
        IdentityClusterRepository.ReconciliationRunSnapshot snapshot = tx.inTransaction(() ->
                clusterRepo.saveRun(new IdentityClusterRepository.ReconciliationRunSnapshot(UUID.randomUUID(), now, 2, 2, 1, List.of(cluster))));

        IdentityClusterRepository.ReconciliationRunSnapshot loaded = tx.inTransaction(() -> clusterRepo.findLatestRun().orElseThrow());
        assertEquals(snapshot.runId(), loaded.runId());
        assertEquals(1, loaded.clusters().size());
        assertEquals(2, loaded.clusters().get(0).getMemberRecordIds().size());
        assertEquals(1, loaded.clusters().get(0).getEvidence().size());

        IdentityClusterRepository.ClusterDetails details = tx.inTransaction(() -> clusterRepo.findClusterDetails(cluster.getId()).orElseThrow());
        assertEquals(2, details.members().size());
        assertEquals("CRM", details.members().get(0).sourceCode());
    }
}
