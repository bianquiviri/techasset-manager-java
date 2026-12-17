package com.acme.idrecon.domain.model;

import com.acme.idrecon.domain.exception.ValidationException;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class DataSource {

    private final UUID id;
    private final SourceCode sourceCode;
    private final String name;
    private final Instant createdAt;

    public DataSource(UUID id, SourceCode sourceCode, String name, Instant createdAt) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.sourceCode = Objects.requireNonNull(sourceCode, "sourceCode is required");
        if (name == null || name.isBlank()) {
            throw new ValidationException("source name is required");
        }
        this.name = name.trim();
        if (this.name.length() > 255) {
            throw new ValidationException("source name must be at most 255 characters");
        }
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
    }

    public static DataSource register(UUID id, String sourceCode, String name, Instant createdAt) {
        return new DataSource(id, SourceCode.of(sourceCode), name, createdAt);
    }

    public UUID getId() {
        return id;
    }

    public SourceCode getSourceCode() {
        return sourceCode;
    }

    public String getName() {
        return name;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
