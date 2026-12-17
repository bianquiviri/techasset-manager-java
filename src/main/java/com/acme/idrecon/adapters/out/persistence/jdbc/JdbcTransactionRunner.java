package com.acme.idrecon.adapters.out.persistence.jdbc;

import com.acme.idrecon.application.port.out.TransactionRunner;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;
import java.util.function.Supplier;

public class JdbcTransactionRunner implements TransactionRunner {

    private final DataSource dataSource;
    private final JdbcConnectionHolder connectionHolder;

    public JdbcTransactionRunner(DataSource dataSource, JdbcConnectionHolder connectionHolder) {
        this.dataSource = Objects.requireNonNull(dataSource);
        this.connectionHolder = Objects.requireNonNull(connectionHolder);
    }

    @Override
    public <T> T inTransaction(Supplier<T> action) {
        if (connectionHolder.hasConnection()) {
            return action.get();
        }
        try (Connection connection = dataSource.getConnection()) {
            boolean previousAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            connectionHolder.set(connection);
            try {
                T result = action.get();
                connection.commit();
                return result;
            } catch (RuntimeException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
                throw e;
            } finally {
                connectionHolder.clear();
                try {
                    connection.setAutoCommit(previousAutoCommit);
                } catch (SQLException ignored) {
                    // connection is being closed by try-with-resources
                }
            }
        } catch (SQLException e) {
            throw new PersistenceException("Database transaction failed", e);
        }
    }
}
