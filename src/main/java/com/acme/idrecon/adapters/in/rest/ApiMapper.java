package com.acme.idrecon.adapters.in.rest;

import com.acme.idrecon.application.port.out.IdentityClusterRepository;
import com.acme.idrecon.application.service.RegisterIdentityRecordCommand;
import com.acme.idrecon.domain.model.DataSource;
import com.acme.idrecon.domain.model.IdentityCluster;
import com.acme.idrecon.domain.model.IdentityRecord;
import com.acme.idrecon.domain.model.MatchEvidence;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public final class ApiMapper {
    private ApiMapper() {}

    public static ApiDtos.SourceResponse toResponse(DataSource source) {
        return new ApiDtos.SourceResponse(source.getId(), source.getSourceCode().value(), source.getName(), source.getCreatedAt());
    }

    public static RegisterIdentityRecordCommand toCommand(String sourceCode, ApiDtos.RegisterIdentityRecordRequest request) {
        Set<RegisterIdentityRecordCommand.ReferenceCommand> refs = request.verifiedReferences() == null ? Set.of()
                : request.verifiedReferences().stream()
                .map(r -> new RegisterIdentityRecordCommand.ReferenceCommand(r.referenceType(), r.namespace(), r.value()))
                .collect(Collectors.toSet());
        Map<String, String> attributes = request.attributes() == null ? Map.of() : request.attributes();
        return new RegisterIdentityRecordCommand(sourceCode, request.externalIdentifier(), request.displayName(), attributes, refs);
    }

    public static ApiDtos.IdentityRecordResponse toResponse(IdentityRecord record, String sourceCode) {
        List<ApiDtos.VerifiedReferenceResponse> refs = record.getVerifiedReferences().stream()
                .sorted(Comparator.comparing((com.acme.idrecon.domain.model.VerifiedReference r) -> r.type().value())
                        .thenComparing(r -> r.namespace().value())
                        .thenComparing(com.acme.idrecon.domain.model.VerifiedReference::value))
                .map(r -> new ApiDtos.VerifiedReferenceResponse(r.type().value(), r.namespace().value(), r.value(), r.verified()))
                .toList();
        return new ApiDtos.IdentityRecordResponse(
                record.getId(),
                record.getSourceId(),
                sourceCode,
                record.getExternalIdentifier().value(),
                record.getDisplayName(),
                record.getAttributes(),
                refs,
                record.getCreatedAt()
        );
    }

    public static ApiDtos.ReconciliationResponse toResponse(IdentityClusterRepository.ReconciliationRunSnapshot snapshot) {
        List<ApiDtos.ClusterSummaryResponse> clusters = snapshot.clusters().stream().map(ApiMapper::toSummary).toList();
        return new ApiDtos.ReconciliationResponse(
                snapshot.runId(),
                snapshot.createdAt(),
                snapshot.recordCount(),
                snapshot.matchedRecordCount(),
                snapshot.clusterCount(),
                clusters
        );
    }

    public static ApiDtos.ClusterSummaryResponse toSummary(IdentityCluster cluster) {
        return new ApiDtos.ClusterSummaryResponse(
                cluster.getId(),
                cluster.getClusterKey(),
                cluster.getMemberRecordIds().size(),
                cluster.getMemberRecordIds(),
                cluster.getEvidence().stream().map(ApiMapper::toResponse).toList()
        );
    }

    public static ApiDtos.ClusterDetailsResponse toResponse(IdentityClusterRepository.ClusterDetails details) {
        List<ApiDtos.ClusterMemberResponse> members = details.members().stream()
                .map(m -> new ApiDtos.ClusterMemberResponse(m.recordId(), m.sourceId(), m.sourceCode(), m.externalIdentifier(), m.displayName()))
                .toList();
        return new ApiDtos.ClusterDetailsResponse(
                details.cluster().getId(),
                details.cluster().getClusterKey(),
                details.cluster().getMemberRecordIds().size(),
                members,
                details.evidence().stream().map(ApiMapper::toResponse).toList()
        );
    }

    public static ApiDtos.MatchEvidenceResponse toResponse(MatchEvidence evidence) {
        return new ApiDtos.MatchEvidenceResponse(
                evidence.leftRecordId(),
                evidence.rightRecordId(),
                evidence.namespace().value(),
                evidence.referenceType().value(),
                evidence.referenceValue(),
                evidence.rule()
        );
    }
}
