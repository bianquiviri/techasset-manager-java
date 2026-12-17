package com.acme.idrecon.application.service;

import java.util.Map;
import java.util.Set;

public record RegisterIdentityRecordCommand(
        String sourceCode,
        String externalIdentifier,
        String displayName,
        Map<String, String> attributes,
        Set<ReferenceCommand> verifiedReferences
) {
    public record ReferenceCommand(String referenceType, String namespace, String value) {}
}
