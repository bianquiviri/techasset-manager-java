package com.acme.idrecon.adapters.out.persistence.jdbc;

import com.acme.idrecon.application.port.out.DataSourceRepository;
import com.acme.idrecon.domain.model.DataSource;
import com.acme.idrecon.domain.model.SourceCode;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class JdbcDataSourceRepository implements DataSourceRepository {

    private final JdbcConnectionHolder connectionHolder;
    private final javax.sql.DataSource dataSource;

    public JdbcDataSourceRepository(JdbcConnectionHolder connectionHolder) {
        this(connectionHolder, null);
    }

    public JdbcDataSourceRepository(JdbcConnectionHolder connectionHolder, javax.sql.DataSource dataSource) {
        this.connectionHolder = connectionHolder;
        this.dataSource = dataSource;
    }

    private ConnectionScope openScope() throws SQLException {
        Connection bound = connectionHolder.getOrNull();
        if (bound != null) {
            return new ConnectionScope(bound, false);
        }
        if (dataSource == null) {
            throw new IllegalStateException("No JDBC connection bound to current thread. Use TransactionRunner.");
        }
        return new ConnectionScope(dataSource.getConnection(), true);
    }

    private record ConnectionScope(Connection connection, boolean closeable) implements AutoCloseable {
        @Override public void close() throws SQLException { if (closeable) connection.close(); }
    }

    @Override
    public DataSource save(DataSource dataSource) {
        final String sql = "INSERT INTO data_sources (id, source_code, name, created_at) VALUES (?, ?, ?, ?)";
        try (ConnectionScope scope = openScope(); PreparedStatement ps = scope.connection().prepareStatement(sql)) {
            ps.setObject(1, dataSource.getId());
            ps.setString(2, dataSource.getSourceCode().value());
            ps.setString(3, dataSource.getName());
            ps.setTimestamp(4, Timestamp.from(dataSource.getCreatedAt()));
            ps.executeUpdate();
            return dataSource;
        } catch (SQLException e) {
            throw new PersistenceException("Failed to save data source", e);
        }
    }

    @Override
    public Optional<DataSource> findById(UUID id) {
        final String sql = "SELECT id, source_code, name, created_at FROM data_sources WHERE id = ?";
        try (ConnectionScope scope = openScope(); PreparedStatement ps = scope.connection().prepareStatement(sql)) {
            ps.setObject(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(map(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new PersistenceException("Failed to find data source by id", e);
        }
    }

    @Override
    public Optional<DataSource> findByCode(SourceCode sourceCode) {
        final String sql = "SELECT id, source_code, name, created_at FROM data_sources WHERE source_code = ?";
        try (ConnectionScope scope = openScope(); PreparedStatement ps = scope.connection().prepareStatement(sql)) {
            ps.setString(1, sourceCode.value());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(map(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new PersistenceException("Failed to find data source by code", e);
        }
    }

    @Override
    public List<DataSource> findAll() {
        final String sql = "SELECT id, source_code, name, created_at FROM data_sources ORDER BY source_code";
        try (ConnectionScope scope = openScope(); PreparedStatement ps = scope.connection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<DataSource> result = new ArrayList<>();
            while (rs.next()) {
                result.add(map(rs));
            }
            return result;
        } catch (SQLException e) {
            throw new PersistenceException("Failed to list data sources", e);
        }
    }

    private DataSource map(ResultSet rs) throws SQLException {
        UUID id = rs.getObject("id", UUID.class);
        String code = rs.getString("source_code");
        String name = rs.getString("name");
        Instant createdAt = rs.getTimestamp("created_at").toInstant();
        return new DataSource(id, SourceCode.of(code), name, createdAt);
    }
}
