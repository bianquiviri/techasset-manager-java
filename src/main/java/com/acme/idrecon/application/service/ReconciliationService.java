package com.acme.idrecon.application.service;

import com.acme.idrecon.application.port.out.IdentityClusterRepository;
import com.acme.idrecon.application.port.out.IdentityRecordRepository;
import com.acme.idrecon.application.port.out.TransactionRunner;
import com.acme.idrecon.domain.exception.NotFoundException;
import com.acme.idrecon.domain.model.IdentityCluster;
import com.acme.idrecon.domain.model.IdentityRecord;
import com.acme.idrecon.domain.service.IdentityMatchingService;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class ReconciliationService {

    private final IdentityRecordRepository identityRecordRepository;
    private final IdentityClusterRepository identityClusterRepository;
    private final IdentityMatchingService identityMatchingService;
    private final TransactionRunner transactionRunner;

    public ReconciliationService(IdentityRecordRepository identityRecordRepository,
                                 IdentityClusterRepository identityClusterRepository,
                                 IdentityMatchingService identityMatchingService,
                                 TransactionRunner transactionRunner) {
        this.identityRecordRepository = Objects.requireNonNull(identityRecordRepository);
        this.identityClusterRepository = Objects.requireNonNull(identityClusterRepository);
        this.identityMatchingService = Objects.requireNonNull(identityMatchingService);
        this.transactionRunner = Objects.requireNonNull(transactionRunner);
    }

    public IdentityClusterRepository.ReconciliationRunSnapshot reconcile() {
        return transactionRunner.inTransaction(() -> {
            Instant now = Instant.now();
            List<IdentityRecord> records = identityRecordRepository.findAll();
            List<IdentityCluster> clusters = identityMatchingService.reconcile(records, now);
            int matchedRecordCount = (int) clusters.stream()
                    .filter(c -> c.getMemberRecordIds().size() > 1)
                    .flatMap(c -> c.getMemberRecordIds().stream())
                    .distinct()
                    .count();
            IdentityClusterRepository.ReconciliationRunSnapshot snapshot =
                    new IdentityClusterRepository.ReconciliationRunSnapshot(
                            UUID.randomUUID(),
                            now,
                            records.size(),
                            matchedRecordCount,
                            clusters.size(),
                            clusters
                    );
            return identityClusterRepository.saveRun(snapshot);
        });
    }

    public IdentityClusterRepository.ReconciliationRunSnapshot getLatestRun() {
        return identityClusterRepository.findLatestRun()
                .orElseThrow(() -> new NotFoundException("No reconciliation run found. Trigger POST /api/reconciliations first."));
    }

    public IdentityClusterRepository.ClusterDetails getClusterDetails(UUID clusterId) {
        return identityClusterRepository.findClusterDetails(clusterId)
                .orElseThrow(() -> new NotFoundException("Cluster not found: " + clusterId));
    }
}
