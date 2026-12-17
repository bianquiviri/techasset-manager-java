package com.acme.idrecon.domain.model;

import com.acme.idrecon.domain.exception.ValidationException;

import java.util.Objects;

public record VerifiedReference(
        ReferenceType type,
        IdentifierNamespace namespace,
        String value,
        boolean verified
) {

    public VerifiedReference {
        if (type == null) {
            throw new ValidationException("reference type is required");
        }
        if (namespace == null) {
            throw new ValidationException("reference namespace is required");
        }
        if (value == null || value.isBlank()) {
            throw new ValidationException("reference value is required");
        }
        value = value.trim();
        if (value.length() > 500) {
            throw new ValidationException("reference value must be at most 500 characters");
        }
        if (!verified) {
            throw new ValidationException("only verified references can be registered in this MVP");
        }
    }

    public static VerifiedReference verified(String type, String namespace, String value) {
        return new VerifiedReference(ReferenceType.of(type), IdentifierNamespace.of(namespace), value, true);
    }

    public String normalizedMatchKey() {
        return namespace.value() + "|" + type.value() + "|" + value;
    }
}
