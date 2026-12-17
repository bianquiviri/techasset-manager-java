package com.acme.idrecon.application.port.out;

import com.acme.idrecon.domain.model.ExternalIdentifier;
import com.acme.idrecon.domain.model.IdentityRecord;
import com.acme.idrecon.domain.model.SourceCode;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IdentityRecordRepository {
    IdentityRecord save(IdentityRecord record);

    Optional<IdentityRecord> findById(UUID id);

    List<IdentityRecord> findAll();

    List<IdentityRecord> findBySourceCode(SourceCode sourceCode);

    boolean existsBySourceIdAndExternalIdentifier(UUID sourceId, ExternalIdentifier externalIdentifier);
}
