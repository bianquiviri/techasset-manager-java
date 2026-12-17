package com.acme.idrecon.adapters.out.persistence.jdbc;

import com.acme.idrecon.application.port.out.IdentityRecordRepository;
import com.acme.idrecon.domain.model.ExternalIdentifier;
import com.acme.idrecon.domain.model.IdentityRecord;
import com.acme.idrecon.domain.model.SourceCode;
import com.acme.idrecon.domain.model.VerifiedReference;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class JdbcIdentityRecordRepository implements IdentityRecordRepository {

    private static final TypeReference<Map<String, String>> MAP_TYPE = new TypeReference<>() {};

    private final JdbcConnectionHolder connectionHolder;
    private final ObjectMapper objectMapper;
    private final javax.sql.DataSource dataSource;

    public JdbcIdentityRecordRepository(JdbcConnectionHolder connectionHolder, ObjectMapper objectMapper) {
        this(connectionHolder, objectMapper, null);
    }

    public JdbcIdentityRecordRepository(JdbcConnectionHolder connectionHolder, ObjectMapper objectMapper, javax.sql.DataSource dataSource) {
        this.connectionHolder = connectionHolder;
        this.objectMapper = objectMapper;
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
    public IdentityRecord save(IdentityRecord record) {
        final String sql = "INSERT INTO identity_records (id, source_id, external_identifier, display_name, attributes_json, created_at) VALUES (?, ?, ?, ?, ?, ?)";
        try (ConnectionScope scope = openScope(); PreparedStatement ps = scope.connection().prepareStatement(sql)) {
            ps.setObject(1, record.getId());
            ps.setObject(2, record.getSourceId());
            ps.setString(3, record.getExternalIdentifier().value());
            ps.setString(4, record.getDisplayName());
            ps.setString(5, writeAttributes(record.getAttributes()));
            ps.setTimestamp(6, Timestamp.from(record.getCreatedAt()));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("Failed to save identity record", e);
        }
        saveReferences(record);
        return record;
    }

    private void saveReferences(IdentityRecord record) {
        if (record.getVerifiedReferences().isEmpty()) {
            return;
        }
        final String sql = "INSERT INTO identity_references (id, record_id, reference_type, namespace, reference_value, verified) VALUES (?, ?, ?, ?, ?, ?)";
        try (ConnectionScope scope = openScope(); PreparedStatement ps = scope.connection().prepareStatement(sql)) {
            for (VerifiedReference ref : record.getVerifiedReferences()) {
                ps.setObject(1, UUID.randomUUID());
                ps.setObject(2, record.getId());
                ps.setString(3, ref.type().value());
                ps.setString(4, ref.namespace().value());
                ps.setString(5, ref.value());
                ps.setBoolean(6, ref.verified());
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (SQLException e) {
            throw new PersistenceException("Failed to save identity references", e);
        }
    }

    @Override
    public Optional<IdentityRecord> findById(UUID id) {
        final String sql = "SELECT id, source_id, external_identifier, display_name, attributes_json, created_at FROM identity_records WHERE id = ?";
        try (ConnectionScope scope = openScope(); PreparedStatement ps = scope.connection().prepareStatement(sql)) {
            ps.setObject(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    IdentityRecord record = mapRecord(rs);
                    return Optional.of(withReferences(record));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new PersistenceException("Failed to find identity record by id", e);
        }
    }

    @Override
    public List<IdentityRecord> findAll() {
        final String sql = "SELECT id, source_id, external_identifier, display_name, attributes_json, created_at FROM identity_records ORDER BY created_at, id";
        return queryRecords(sql, ps -> { });
    }

    @Override
    public List<IdentityRecord> findBySourceCode(SourceCode sourceCode) {
        final String sql = "SELECT r.id, r.source_id, r.external_identifier, r.display_name, r.attributes_json, r.created_at " +
                "FROM identity_records r JOIN data_sources s ON s.id = r.source_id WHERE s.source_code = ? ORDER BY r.created_at, r.id";
        return queryRecords(sql, ps -> ps.setString(1, sourceCode.value()));
    }

    @Override
    public boolean existsBySourceIdAndExternalIdentifier(UUID sourceId, ExternalIdentifier externalIdentifier) {
        final String sql = "SELECT 1 FROM identity_records WHERE source_id = ? AND external_identifier = ?";
        try (ConnectionScope scope = openScope(); PreparedStatement ps = scope.connection().prepareStatement(sql)) {
            ps.setObject(1, sourceId);
            ps.setString(2, externalIdentifier.value());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new PersistenceException("Failed to check identity record uniqueness", e);
        }
    }

    private interface StatementConfigurer {
        void configure(PreparedStatement ps) throws SQLException;
    }

    private List<IdentityRecord> queryRecords(String sql, StatementConfigurer configurer) {
        try (ConnectionScope scope = openScope(); PreparedStatement ps = scope.connection().prepareStatement(sql)) {
            configurer.configure(ps);
            try (ResultSet rs = ps.executeQuery()) {
                List<IdentityRecord> records = new ArrayList<>();
                while (rs.next()) {
                    records.add(mapRecord(rs));
                }
                if (records.isEmpty()) {
                    return records;
                }
                Map<UUID, Set<VerifiedReference>> refsByRecord = loadReferences(records.stream().map(IdentityRecord::getId).toList());
                List<IdentityRecord> hydrated = new ArrayList<>(records.size());
                for (IdentityRecord record : records) {
                    hydrated.add(new IdentityRecord(
                            record.getId(),
                            record.getSourceId(),
                            record.getExternalIdentifier(),
                            record.getDisplayName(),
                            record.getAttributes(),
                            refsByRecord.getOrDefault(record.getId(), Set.of()),
                            record.getCreatedAt()
                    ));
                }
                return hydrated;
            }
        } catch (SQLException e) {
            throw new PersistenceException("Failed to query identity records", e);
        }
    }

    private IdentityRecord withReferences(IdentityRecord record) {
        Map<UUID, Set<VerifiedReference>> refs = loadReferences(List.of(record.getId()));
        return new IdentityRecord(record.getId(), record.getSourceId(), record.getExternalIdentifier(),
                record.getDisplayName(), record.getAttributes(), refs.getOrDefault(record.getId(), Set.of()), record.getCreatedAt());
    }

    private Map<UUID, Set<VerifiedReference>> loadReferences(List<UUID> recordIds) {
        if (recordIds.isEmpty()) {
            return Map.of();
        }
        String placeholders = String.join(",", recordIds.stream().map(id -> "?").toList());
        final String sql = "SELECT record_id, reference_type, namespace, reference_value, verified " +
                "FROM identity_references WHERE record_id IN (" + placeholders + ") ORDER BY reference_type, namespace, reference_value";
        try (ConnectionScope scope = openScope(); PreparedStatement ps = scope.connection().prepareStatement(sql)) {
            for (int i = 0; i < recordIds.size(); i++) {
                ps.setObject(i + 1, recordIds.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                Map<UUID, Set<VerifiedReference>> result = new LinkedHashMap<>();
                while (rs.next()) {
                    UUID recordId = rs.getObject("record_id", UUID.class);
                    VerifiedReference ref = new VerifiedReference(
                            new com.acme.idrecon.domain.model.ReferenceType(rs.getString("reference_type")),
                            new com.acme.idrecon.domain.model.IdentifierNamespace(rs.getString("namespace")),
                            rs.getString("reference_value"),
                            rs.getBoolean("verified")
                    );
                    // only verified refs should exist per domain; but tolerate stored rows
                    if (ref.verified()) {
                        result.computeIfAbsent(recordId, k -> new LinkedHashSet<>()).add(ref);
                    }
                }
                return result;
            }
        } catch (SQLException e) {
            throw new PersistenceException("Failed to load identity references", e);
        }
    }

    private IdentityRecord mapRecord(ResultSet rs) throws SQLException {
        UUID id = rs.getObject("id", UUID.class);
        UUID sourceId = rs.getObject("source_id", UUID.class);
        String externalIdentifier = rs.getString("external_identifier");
        String displayName = rs.getString("display_name");
        String attributesJson = rs.getString("attributes_json");
        Instant createdAt = rs.getTimestamp("created_at").toInstant();
        Map<String, String> attributes = readAttributes(attributesJson);
        return new IdentityRecord(id, sourceId, ExternalIdentifier.of(externalIdentifier), displayName, attributes, Set.of(), createdAt);
    }

    private String writeAttributes(Map<String, String> attributes) {
        try {
            return objectMapper.writeValueAsString(attributes == null ? Map.of() : attributes);
        } catch (JsonProcessingException e) {
            throw new PersistenceException("Failed to serialize attributes", e);
        }
    }

    private Map<String, String> readAttributes(String json) {
        try {
            if (json == null || json.isBlank()) {
                return Map.of();
            }
            return objectMapper.readValue(json, MAP_TYPE);
        } catch (JsonProcessingException e) {
            throw new PersistenceException("Failed to deserialize attributes", e);
        }
    }
}
