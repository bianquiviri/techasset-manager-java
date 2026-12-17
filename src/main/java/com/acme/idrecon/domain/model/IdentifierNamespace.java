package com.acme.idrecon.domain.model;

import com.acme.idrecon.domain.exception.ValidationException;

public record IdentifierNamespace(String value) {

    public IdentifierNamespace {
        if (value == null || value.isBlank()) {
            throw new ValidationException("reference namespace is required");
        }
        value = value.trim();
        if (value.length() > 100) {
            throw new ValidationException("reference namespace must be at most 100 characters");
        }
    }

    public static IdentifierNamespace of(String value) {
        return new IdentifierNamespace(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
