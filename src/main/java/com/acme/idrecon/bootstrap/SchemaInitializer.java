package com.acme.idrecon.bootstrap;

import com.acme.idrecon.adapters.out.persistence.jdbc.PersistenceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

@Component
@Order(0)
public class SchemaInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SchemaInitializer.class);

    private final DataSource dataSource;
    private final Resource schemaResource;
    private final boolean enabled;

    public SchemaInitializer(DataSource dataSource,
                             @Value("classpath:db/schema.sql") Resource schemaResource,
                             @Value("${app.schema.init-enabled:true}") boolean enabled) {
        this.dataSource = dataSource;
        this.schemaResource = schemaResource;
        this.enabled = enabled;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled) {
            log.info("Schema initialization disabled");
            return;
        }
        String sql = stripComments(loadSql());
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            for (String chunk : sql.split(";")) {
                String trimmed = chunk.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                statement.execute(trimmed);
            }
            log.info("Database schema initialized");
        } catch (SQLException e) {
            throw new PersistenceException("Failed to initialize database schema", e);
        }
    }

    private String stripComments(String sql) {
        StringBuilder result = new StringBuilder();
        for (String line : sql.split("\\R")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("--") || trimmed.isEmpty()) {
                continue;
            }
            result.append(line).append('\n');
        }
        return result.toString();
    }

    private String loadSql() {
        try (InputStream in = schemaResource.getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new PersistenceException("Failed to read schema.sql", e);
        }
    }
}
