package com.acme.idrecon.domain.model;

import java.util.Objects;
import java.util.UUID;

public record MatchEvidence(
        UUID leftRecordId,
        UUID rightRecordId,
        IdentifierNamespace namespace,
        ReferenceType referenceType,
        String referenceValue,
        String rule
) {

    public static final String RULE_EXACT_VERIFIED_REFERENCE = "EXACT_VERIFIED_REFERENCE";

    public MatchEvidence {
        Objects.requireNonNull(leftRecordId, "leftRecordId is required");
        Objects.requireNonNull(rightRecordId, "rightRecordId is required");
        Objects.requireNonNull(namespace, "namespace is required");
        Objects.requireNonNull(referenceType, "referenceType is required");
        Objects.requireNonNull(referenceValue, "referenceValue is required");
        Objects.requireNonNull(rule, "rule is required");
        if (leftRecordId.equals(rightRecordId)) {
            throw new IllegalArgumentException("evidence must reference two different records");
        }
        // canonical ordering for deterministic output
        if (leftRecordId.compareTo(rightRecordId) > 0) {
            UUID tmp = leftRecordId;
            leftRecordId = rightRecordId;
            rightRecordId = tmp;
        }
    }

    public static MatchEvidence exactVerified(UUID left, UUID right, VerifiedReference reference) {
        return new MatchEvidence(
                left,
                right,
                reference.namespace(),
                reference.type(),
                reference.value(),
                RULE_EXACT_VERIFIED_REFERENCE
        );
    }
}
