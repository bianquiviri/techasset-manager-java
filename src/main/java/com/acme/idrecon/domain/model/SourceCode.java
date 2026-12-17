package com.acme.idrecon.domain.model;

import com.acme.idrecon.domain.exception.ValidationException;

import java.util.Objects;

public record SourceCode(String value) {

    public SourceCode {
        if (value == null || value.isBlank()) {
            throw new ValidationException("sourceCode is required");
        }
        value = value.trim();
        if (value.length() > 100) {
            throw new ValidationException("sourceCode must be at most 100 characters");
        }
    }

    public static SourceCode of(String value) {
        return new SourceCode(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
