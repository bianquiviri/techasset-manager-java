package com.acme.idrecon.application.service;

import com.acme.idrecon.application.port.out.DataSourceRepository;
import com.acme.idrecon.application.port.out.IdentityRecordRepository;
import com.acme.idrecon.application.port.out.TransactionRunner;
import com.acme.idrecon.domain.exception.ConflictException;
import com.acme.idrecon.domain.exception.NotFoundException;
import com.acme.idrecon.domain.model.DataSource;
import com.acme.idrecon.domain.model.ExternalIdentifier;
import com.acme.idrecon.domain.model.IdentityRecord;
import com.acme.idrecon.domain.model.SourceCode;
import com.acme.idrecon.domain.model.VerifiedReference;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public class IdentityRegistryService {

    private final DataSourceRepository dataSourceRepository;
    private final IdentityRecordRepository identityRecordRepository;
    private final TransactionRunner transactionRunner;

    public IdentityRegistryService(DataSourceRepository dataSourceRepository,
                                   IdentityRecordRepository identityRecordRepository,
                                   TransactionRunner transactionRunner) {
        this.dataSourceRepository = Objects.requireNonNull(dataSourceRepository);
        this.identityRecordRepository = Objects.requireNonNull(identityRecordRepository);
        this.transactionRunner = Objects.requireNonNull(transactionRunner);
    }

    public DataSource registerSource(RegisterSourceCommand command) {
        Objects.requireNonNull(command, "command is required");
        return transactionRunner.inTransaction(() -> {
            SourceCode sourceCode = SourceCode.of(command.sourceCode());
            dataSourceRepository.findByCode(sourceCode).ifPresent(existing -> {
                throw new ConflictException("Data source already exists for sourceCode '" + sourceCode.value() + "'");
            });
            DataSource source = DataSource.register(UUID.randomUUID(), sourceCode.value(), command.name(), Instant.now());
            return dataSourceRepository.save(source);
        });
    }

    public List<DataSource> listSources() {
        return dataSourceRepository.findAll();
    }

    public DataSource getSourceByCode(String sourceCode) {
        return dataSourceRepository.findByCode(SourceCode.of(sourceCode))
                .orElseThrow(() -> new NotFoundException("Data source not found: " + sourceCode));
    }

    public IdentityRecord registerIdentityRecord(RegisterIdentityRecordCommand command) {
        Objects.requireNonNull(command, "command is required");
        return transactionRunner.inTransaction(() -> {
            DataSource source = getSourceByCode(command.sourceCode());
            ExternalIdentifier externalIdentifier = ExternalIdentifier.of(command.externalIdentifier());
            if (identityRecordRepository.existsBySourceIdAndExternalIdentifier(source.getId(), externalIdentifier)) {
                throw new ConflictException("Identity record already exists for source '" + source.getSourceCode().value()
                        + "' and externalIdentifier '" + externalIdentifier.value() + "'");
            }
            Set<VerifiedReference> references = toReferences(command.verifiedReferences());
            IdentityRecord record = IdentityRecord.create(
                    UUID.randomUUID(),
                    source.getId(),
                    externalIdentifier.value(),
                    command.displayName(),
                    command.attributes(),
                    references,
                    Instant.now()
            );
            return identityRecordRepository.save(record);
        });
    }

    public List<IdentityRecord> listIdentityRecords(String sourceCode) {
        if (sourceCode == null || sourceCode.isBlank()) {
            return identityRecordRepository.findAll();
        }
        // ensure source exists for a clear 404
        getSourceByCode(sourceCode);
        return identityRecordRepository.findBySourceCode(SourceCode.of(sourceCode));
    }

    public IdentityRecord getIdentityRecord(UUID id) {
        Objects.requireNonNull(id, "id is required");
        return identityRecordRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Identity record not found: " + id));
    }

    private static Set<VerifiedReference> toReferences(Set<RegisterIdentityRecordCommand.ReferenceCommand> commands) {
        if (commands == null || commands.isEmpty()) {
            return Set.of();
        }
        Set<VerifiedReference> references = new LinkedHashSet<>();
        for (RegisterIdentityRecordCommand.ReferenceCommand command : commands) {
            if (command == null) {
                continue;
            }
            references.add(VerifiedReference.verified(command.referenceType(), command.namespace(), command.value()));
        }
        return references;
    }
}
