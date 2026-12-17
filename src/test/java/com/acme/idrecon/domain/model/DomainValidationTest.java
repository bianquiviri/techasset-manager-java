package com.acme.idrecon.domain.model;

import com.acme.idrecon.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class DomainValidationTest {

    @Test
    void sourceCodeIsRequired() {
        assertThrows(ValidationException.class, () -> SourceCode.of(" "));
        assertThrows(ValidationException.class, () -> SourceCode.of(null));
    }

    @Test
    void dataSourceRequiresName() {
        assertThrows(ValidationException.class, () -> DataSource.register(UUID.randomUUID(), "CRM", " ", Instant.now()));
    }

    @Test
    void externalIdentifierIsRequired() {
        assertThrows(ValidationException.class, () -> ExternalIdentifier.of(""));
    }

    @Test
    void identityRecordRequiresDisplayName() {
        assertThrows(ValidationException.class, () -> IdentityRecord.create(
                UUID.randomUUID(), UUID.randomUUID(), "ext-1", "", Map.of(), Set.of(), Instant.now()));
    }

    @Test
    void verifiedReferenceRequiresFields() {
        assertThrows(ValidationException.class, () -> VerifiedReference.verified("", "GLOBAL", "1"));
        assertThrows(ValidationException.class, () -> VerifiedReference.verified("NATIONAL_ID", "", "1"));
        assertThrows(ValidationException.class, () -> VerifiedReference.verified("NATIONAL_ID", "GLOBAL", " "));
    }

    @Test
    void rejectsUnverifiedReferenceInThisMvp() {
        assertThrows(ValidationException.class, () -> new VerifiedReference(ReferenceType.of("EMAIL"), IdentifierNamespace.of("GLOBAL"), "a@b.test", false));
    }

    @Test
    void recordRejectsNullAttributeKey() {
        assertThrows(ValidationException.class, () -> IdentityRecord.create(
                UUID.randomUUID(), UUID.randomUUID(), "ext-1", "Name", java.util.Collections.singletonMap(" ", "v"), Set.of(), Instant.now()));
    }
}
