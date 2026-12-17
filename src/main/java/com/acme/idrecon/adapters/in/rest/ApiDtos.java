package com.acme.idrecon.adapters.in.rest;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class ApiDtos {
    private ApiDtos() {}

    public record RegisterSourceRequest(
            @NotBlank @Size(max = 100) String sourceCode,
            @NotBlank @Size(max = 255) String name
    ) {}

    public record SourceResponse(UUID id, String sourceCode, String name, Instant createdAt) {}

    public record VerifiedReferenceRequest(
            @NotBlank @Size(max = 100) String referenceType,
            @NotBlank @Size(max = 100) String namespace,
            @NotBlank @Size(max = 500) String value
    ) {}

    public record RegisterIdentityRecordRequest(
            @NotBlank @Size(max = 255) String externalIdentifier,
            @NotBlank @Size(max = 255) String displayName,
            Map<@NotBlank String, @NotNull String> attributes,
            Set<@Valid VerifiedReferenceRequest> verifiedReferences
    ) {}

    public record VerifiedReferenceResponse(String referenceType, String namespace, String value, boolean verified) {}

    public record IdentityRecordResponse(
            UUID id,
            UUID sourceId,
            String sourceCode,
            String externalIdentifier,
            String displayName,
            Map<String, String> attributes,
            List<VerifiedReferenceResponse> verifiedReferences,
            Instant createdAt
    ) {}

    public record ReconciliationResponse(
            UUID runId,
            Instant createdAt,
            int recordCount,
            int matchedRecordCount,
            int clusterCount,
            List<ClusterSummaryResponse> clusters
    ) {}

    public record ClusterSummaryResponse(
            UUID clusterId,
            String clusterKey,
            int memberCount,
            List<UUID> memberRecordIds,
            List<MatchEvidenceResponse> evidence
    ) {}

    public record ClusterDetailsResponse(
            UUID clusterId,
            String clusterKey,
            int memberCount,
            List<ClusterMemberResponse> members,
            List<MatchEvidenceResponse> evidence
    ) {}

    public record ClusterMemberResponse(
            UUID recordId,
            UUID sourceId,
            String sourceCode,
            String externalIdentifier,
            String displayName
    ) {}

    public record MatchEvidenceResponse(
            UUID leftRecordId,
            UUID rightRecordId,
            String namespace,
            String referenceType,
            String referenceValue,
            String rule
    ) {}

    public record ErrorResponse(Instant timestamp, int status, String error, String message, String path) {}
}
