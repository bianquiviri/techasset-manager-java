package com.acme.idrecon.domain.model;

import com.acme.idrecon.domain.exception.ValidationException;

public record ReferenceType(String value) {

    public ReferenceType {
        if (value == null || value.isBlank()) {
            throw new ValidationException("reference type is required");
        }
        value = value.trim().toUpperCase();
        if (value.length() > 100) {
            throw new ValidationException("reference type must be at most 100 characters");
        }
    }

    public static ReferenceType of(String value) {
        return new ReferenceType(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
