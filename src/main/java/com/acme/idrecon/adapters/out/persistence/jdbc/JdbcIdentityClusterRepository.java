package com.acme.idrecon.adapters.out.persistence.jdbc;

import com.acme.idrecon.application.port.out.IdentityClusterRepository;
import com.acme.idrecon.domain.model.IdentityCluster;
import com.acme.idrecon.domain.model.MatchEvidence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class JdbcIdentityClusterRepository implements IdentityClusterRepository {

    private final JdbcConnectionHolder connectionHolder;
    private final javax.sql.DataSource dataSource;

    public JdbcIdentityClusterRepository(JdbcConnectionHolder connectionHolder) {
        this(connectionHolder, null);
    }

    public JdbcIdentityClusterRepository(JdbcConnectionHolder connectionHolder, javax.sql.DataSource dataSource) {
        this.connectionHolder = connectionHolder;
        this.dataSource = dataSource;
    }

    private ConnectionScope openScope() throws SQLException {
        Connection bound = connectionHolder.getOrNull();
        if (bound != null) return new ConnectionScope(bound, false);
        if (dataSource == null) throw new IllegalStateException("No JDBC connection bound to current thread. Use TransactionRunner.");
        return new ConnectionScope(dataSource.getConnection(), true);
    }

    private record ConnectionScope(Connection connection, boolean closeable) implements AutoCloseable {
        @Override public void close() throws SQLException { if (closeable) connection.close(); }
    }

    @Override
    public ReconciliationRunSnapshot saveRun(ReconciliationRunSnapshot snapshot) {
        // Delete in dependency order so a rebuild doesn't collide with existing cluster evidence
        // referencing record IDs (cluster_evidence has no ON DELETE CASCADE on record FKs).
        clearAllRuns();
        insertRun(snapshot);
        for (IdentityCluster cluster : snapshot.clusters()) {
            insertCluster(snapshot.runId(), cluster);
            insertMembers(cluster);
            insertEvidence(cluster);
        }
        return snapshot;
    }

    private void clearAllRuns() {
        // Order matters because cluster_evidence references identity_records without cascade.
        final String[] statements = new String[] {
                "DELETE FROM cluster_evidence",
                "DELETE FROM cluster_members",
                "DELETE FROM identity_clusters",
                "DELETE FROM reconciliation_runs"
        };
        try (ConnectionScope scope = openScope(); java.sql.Statement st = scope.connection().createStatement()) {
            for (String sql : statements) {
                st.executeUpdate(sql);
            }
        } catch (SQLException e) {
            throw new PersistenceException("Failed to clear previous reconciliation runs", e);
        }
    }

    private void insertRun(ReconciliationRunSnapshot snapshot) {
        final String sql = "INSERT INTO reconciliation_runs (id, created_at, record_count, matched_record_count, cluster_count) VALUES (?, ?, ?, ?, ?)";
        try (ConnectionScope scope = openScope(); PreparedStatement ps = scope.connection().prepareStatement(sql)) {
            ps.setObject(1, snapshot.runId());
            ps.setTimestamp(2, Timestamp.from(snapshot.createdAt()));
            ps.setInt(3, snapshot.recordCount());
            ps.setInt(4, snapshot.matchedRecordCount());
            ps.setInt(5, snapshot.clusterCount());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("Failed to save reconciliation run", e);
        }
    }

    private void insertCluster(UUID runId, IdentityCluster cluster) {
        final String sql = "INSERT INTO identity_clusters (id, run_id, cluster_key, member_count) VALUES (?, ?, ?, ?)";
        try (ConnectionScope scope = openScope(); PreparedStatement ps = scope.connection().prepareStatement(sql)) {
            ps.setObject(1, cluster.getId());
            ps.setObject(2, runId);
            ps.setString(3, cluster.getClusterKey());
            ps.setInt(4, cluster.getMemberRecordIds().size());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("Failed to save identity cluster", e);
        }
    }

    private void insertMembers(IdentityCluster cluster) {
        final String sql = "INSERT INTO cluster_members (cluster_id, record_id) VALUES (?, ?)";
        try (ConnectionScope scope = openScope(); PreparedStatement ps = scope.connection().prepareStatement(sql)) {
            for (UUID recordId : cluster.getMemberRecordIds()) {
                ps.setObject(1, cluster.getId());
                ps.setObject(2, recordId);
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (SQLException e) {
            throw new PersistenceException("Failed to save cluster members", e);
        }
    }

    private void insertEvidence(IdentityCluster cluster) {
        if (cluster.getEvidence().isEmpty()) {
            return;
        }
        final String sql = "INSERT INTO cluster_evidence (id, cluster_id, left_record_id, right_record_id, namespace, reference_type, reference_value, rule) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (ConnectionScope scope = openScope(); PreparedStatement ps = scope.connection().prepareStatement(sql)) {
            for (MatchEvidence evidence : cluster.getEvidence()) {
                ps.setObject(1, UUID.randomUUID());
                ps.setObject(2, cluster.getId());
                ps.setObject(3, evidence.leftRecordId());
                ps.setObject(4, evidence.rightRecordId());
                ps.setString(5, evidence.namespace().value());
                ps.setString(6, evidence.referenceType().value());
                ps.setString(7, evidence.referenceValue());
                ps.setString(8, evidence.rule());
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (SQLException e) {
            throw new PersistenceException("Failed to save cluster evidence", e);
        }
    }

    @Override
    public Optional<ReconciliationRunSnapshot> findLatestRun() {
        final String runSql = "SELECT id, created_at, record_count, matched_record_count, cluster_count FROM reconciliation_runs ORDER BY created_at DESC LIMIT 1";
        try (ConnectionScope scope = openScope(); PreparedStatement ps = scope.connection().prepareStatement(runSql);
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                return Optional.empty();
            }
            UUID runId = rs.getObject("id", UUID.class);
            Instant createdAt = rs.getTimestamp("created_at").toInstant();
            int recordCount = rs.getInt("record_count");
            int matchedRecordCount = rs.getInt("matched_record_count");
            int clusterCount = rs.getInt("cluster_count");
            List<IdentityCluster> clusters = loadClustersForRun(runId, createdAt);
            return Optional.of(new ReconciliationRunSnapshot(runId, createdAt, recordCount, matchedRecordCount, clusterCount, clusters));
        } catch (SQLException e) {
            throw new PersistenceException("Failed to load latest reconciliation run", e);
        }
    }

    private List<IdentityCluster> loadClustersForRun(UUID runId, Instant createdAt) throws SQLException {
        final String sql = "SELECT id, cluster_key FROM identity_clusters WHERE run_id = ? ORDER BY member_count DESC, cluster_key";
        try (ConnectionScope scope = openScope(); PreparedStatement ps = scope.connection().prepareStatement(sql)) {
            ps.setObject(1, runId);
            try (ResultSet rs = ps.executeQuery()) {
                List<IdentityCluster> clusters = new ArrayList<>();
                while (rs.next()) {
                    UUID clusterId = rs.getObject("id", UUID.class);
                    String clusterKey = rs.getString("cluster_key");
                    List<UUID> memberIds = loadMemberIds(clusterId);
                    List<MatchEvidence> evidence = loadEvidence(clusterId);
                    clusters.add(new IdentityCluster(clusterId, clusterKey, memberIds, evidence, createdAt));
                }
                return clusters;
            }
        }
    }

    @Override
    public Optional<ClusterDetails> findClusterDetails(UUID clusterId) {
        final String clusterSql = "SELECT c.id, c.run_id, c.cluster_key, r.created_at FROM identity_clusters c JOIN reconciliation_runs r ON r.id = c.run_id WHERE c.id = ?";
        try (ConnectionScope scope = openScope(); PreparedStatement ps = scope.connection().prepareStatement(clusterSql)) {
            ps.setObject(1, clusterId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                UUID id = rs.getObject("id", UUID.class);
                String clusterKey = rs.getString("cluster_key");
                Instant createdAt = rs.getTimestamp("created_at").toInstant();
                List<UUID> memberIds = loadMemberIds(id);
                List<MatchEvidence> evidence = loadEvidence(id);
                IdentityCluster cluster = new IdentityCluster(id, clusterKey, memberIds, evidence, createdAt);
                List<ClusterMemberRecord> members = loadMemberRecords(id);
                return Optional.of(new ClusterDetails(cluster, members, evidence));
            }
        } catch (SQLException e) {
            throw new PersistenceException("Failed to load cluster details", e);
        }
    }

    private List<UUID> loadMemberIds(UUID clusterId) throws SQLException {
        final String sql = "SELECT record_id FROM cluster_members WHERE cluster_id = ? ORDER BY record_id";
        try (ConnectionScope scope = openScope(); PreparedStatement ps = scope.connection().prepareStatement(sql)) {
            ps.setObject(1, clusterId);
            try (ResultSet rs = ps.executeQuery()) {
                List<UUID> ids = new ArrayList<>();
                while (rs.next()) {
                    ids.add(rs.getObject("record_id", UUID.class));
                }
                return ids;
            }
        }
    }

    private List<MatchEvidence> loadEvidence(UUID clusterId) throws SQLException {
        final String sql = "SELECT left_record_id, right_record_id, namespace, reference_type, reference_value, rule " +
                "FROM cluster_evidence WHERE cluster_id = ? ORDER BY namespace, reference_type, reference_value, left_record_id, right_record_id";
        try (ConnectionScope scope = openScope(); PreparedStatement ps = scope.connection().prepareStatement(sql)) {
            ps.setObject(1, clusterId);
            try (ResultSet rs = ps.executeQuery()) {
                List<MatchEvidence> evidence = new ArrayList<>();
                while (rs.next()) {
                    evidence.add(new MatchEvidence(
                            rs.getObject("left_record_id", UUID.class),
                            rs.getObject("right_record_id", UUID.class),
                            new com.acme.idrecon.domain.model.IdentifierNamespace(rs.getString("namespace")),
                            new com.acme.idrecon.domain.model.ReferenceType(rs.getString("reference_type")),
                            rs.getString("reference_value"),
                            rs.getString("rule")
                    ));
                }
                return evidence;
            }
        }
    }

    private List<ClusterMemberRecord> loadMemberRecords(UUID clusterId) throws SQLException {
        final String sql = "SELECT r.id AS record_id, r.source_id, s.source_code, r.external_identifier, r.display_name " +
                "FROM cluster_members cm " +
                "JOIN identity_records r ON r.id = cm.record_id " +
                "JOIN data_sources s ON s.id = r.source_id " +
                "WHERE cm.cluster_id = ? ORDER BY s.source_code, r.external_identifier";
        try (ConnectionScope scope = openScope(); PreparedStatement ps = scope.connection().prepareStatement(sql)) {
            ps.setObject(1, clusterId);
            try (ResultSet rs = ps.executeQuery()) {
                List<ClusterMemberRecord> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(new ClusterMemberRecord(
                            rs.getObject("record_id", UUID.class),
                            rs.getObject("source_id", UUID.class),
                            rs.getString("source_code"),
                            rs.getString("external_identifier"),
                            rs.getString("display_name")
                    ));
                }
                return result;
            }
        }
    }
}
