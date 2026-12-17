package com.acme.idrecon.adapters.out.persistence.jdbc;

import java.sql.Connection;
import java.util.Objects;

public class JdbcConnectionHolder {

    private final ThreadLocal<Connection> holder = new ThreadLocal<>();

    public void set(Connection connection) {
        holder.set(Objects.requireNonNull(connection));
    }

    public Connection get() {
        Connection connection = holder.get();
        if (connection == null) {
            throw new IllegalStateException("No JDBC connection bound to current thread. Use TransactionRunner.");
        }
        return connection;
    }

    public Connection getOrNull() {
        return holder.get();
    }

    public boolean hasConnection() {
        return holder.get() != null;
    }

    public void clear() {
        holder.remove();
    }
}
