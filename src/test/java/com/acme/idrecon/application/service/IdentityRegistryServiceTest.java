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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;

class IdentityRegistryServiceTest {

    private FakeDataSourceRepository sourceRepo;
    private FakeIdentityRecordRepository recordRepo;
    private IdentityRegistryService service;

    @BeforeEach
    void setUp() {
        sourceRepo = new FakeDataSourceRepository();
        recordRepo = new FakeIdentityRecordRepository();
        service = new IdentityRegistryService(sourceRepo, recordRepo, new PassthroughTransactionRunner());
    }

    @Test
    void registersSource() {
        DataSource source = service.registerSource(new RegisterSourceCommand("CRM", "CRM System"));
        assertNotNull(source.getId());
        assertEquals("CRM", source.getSourceCode().value());
        assertEquals("CRM System", source.getName());
    }

    @Test
    void rejectsDuplicateSourceCode() {
        service.registerSource(new RegisterSourceCommand("CRM", "CRM System"));
        assertThrows(ConflictException.class, () -> service.registerSource(new RegisterSourceCommand("CRM", "Other")));
    }

    @Test
    void registersIdentityRecord() {
        service.registerSource(new RegisterSourceCommand("CRM", "CRM System"));
        IdentityRecord record = service.registerIdentityRecord(new RegisterIdentityRecordCommand(
                "CRM", "EXT-1", "Alice", Map.of("k", "v"),
                Set.of(new RegisterIdentityRecordCommand.ReferenceCommand("NATIONAL_ID", "GLOBAL", "ID-1"))
        ));

        assertNotNull(record.getId());
        assertEquals("EXT-1", record.getExternalIdentifier().value());
        assertEquals(1, record.getVerifiedReferences().size());
    }

    @Test
    void rejectsDuplicateExternalIdentifierWithinSameSource() {
        service.registerSource(new RegisterSourceCommand("CRM", "CRM System"));
        service.registerIdentityRecord(new RegisterIdentityRecordCommand("CRM", "EXT-1", "Alice", Map.of(), Set.of()));

        ConflictException ex = assertThrows(ConflictException.class, () -> service.registerIdentityRecord(
                new RegisterIdentityRecordCommand("CRM", "EXT-1", "Alice Duplicate", Map.of(), Set.of())));
        assertTrue(ex.getMessage().contains("already exists"));
    }

    @Test
    void allowsSameExternalIdentifierInDifferentSource() {
        service.registerSource(new RegisterSourceCommand("CRM", "CRM System"));
        service.registerSource(new RegisterSourceCommand("BILLING", "Billing System"));
        service.registerIdentityRecord(new RegisterIdentityRecordCommand("CRM", "EXT-1", "Alice", Map.of(), Set.of()));

        IdentityRecord second = service.registerIdentityRecord(new RegisterIdentityRecordCommand("BILLING", "EXT-1", "Alice Billing", Map.of(), Set.of()));
        assertEquals("EXT-1", second.getExternalIdentifier().value());
    }

    @Test
    void rejectsRecordForUnknownSource() {
        assertThrows(NotFoundException.class, () -> service.registerIdentityRecord(
                new RegisterIdentityRecordCommand("MISSING", "EXT-1", "Alice", Map.of(), Set.of())));
    }

    static class PassthroughTransactionRunner implements TransactionRunner {
        @Override
        public <T> T inTransaction(Supplier<T> action) {
            return action.get();
        }
    }

    static class FakeDataSourceRepository implements DataSourceRepository {
        private final List<DataSource> items = new ArrayList<>();
        @Override public DataSource save(DataSource dataSource) { items.add(dataSource); return dataSource; }
        @Override public Optional<DataSource> findById(UUID id) { return items.stream().filter(s -> s.getId().equals(id)).findFirst(); }
        @Override public Optional<DataSource> findByCode(SourceCode sourceCode) { return items.stream().filter(s -> s.getSourceCode().value().equals(sourceCode.value())).findFirst(); }
        @Override public List<DataSource> findAll() { return List.copyOf(items); }
    }

    static class FakeIdentityRecordRepository implements IdentityRecordRepository {
        private final List<IdentityRecord> items = new ArrayList<>();
        @Override public IdentityRecord save(IdentityRecord record) { items.add(record); return record; }
        @Override public Optional<IdentityRecord> findById(UUID id) { return items.stream().filter(r -> r.getId().equals(id)).findFirst(); }
        @Override public List<IdentityRecord> findAll() { return List.copyOf(items); }
        @Override public List<IdentityRecord> findBySourceCode(SourceCode sourceCode) { return items; }
        @Override public boolean existsBySourceIdAndExternalIdentifier(UUID sourceId, ExternalIdentifier externalIdentifier) {
            return items.stream().anyMatch(r -> r.getSourceId().equals(sourceId) && r.getExternalIdentifier().value().equals(externalIdentifier.value()));
        }
    }
}
