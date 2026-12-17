package com.acme.idrecon.domain.model;

import com.acme.idrecon.domain.exception.ValidationException;

public record ExternalIdentifier(String value) {

    public ExternalIdentifier {
        if (value == null || value.isBlank()) {
            throw new ValidationException("externalIdentifier is required");
        }
        value = value.trim();
        if (value.length() > 255) {
            throw new ValidationException("externalIdentifier must be at most 255 characters");
        }
    }

    public static ExternalIdentifier of(String value) {
        return new ExternalIdentifier(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
