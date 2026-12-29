package com.apiforge.dto;

import com.apiforge.entity.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Set;

public class ManagementDtos {
    public record CreateProjectRequest(
        @NotBlank @Size(min = 2, max = 120) String name,
        @Size(max = 1000) String description
    ) {}

    public record UpdateProjectRequest(
        @NotBlank @Size(min = 2, max = 120) String name,
        @Size(max = 1000) String description,
        ProjectStatus status
    ) {}

    public record ProjectDto(
        Long id,
        String name,
        String slug,
        String description,
        Long ownerId,
        String ownerName,
        ProjectStatus status,
        Role currentUserRole,
        long environmentCount,
        long activeKeyCount,
        Instant createdAt,
        Instant updatedAt
    ) {}

    public record CreateEnvironmentRequest(
        @NotBlank @Size(min = 2, max = 100) String name,
        @NotNull EnvironmentType environmentType,
        @NotBlank @Size(max = 255) String baseUrl,
        @Size(max = 500) String description,
        @NotNull @Min(1) @Max(10000) Integer rateLimit
    ) {}

    public record UpdateEnvironmentRequest(
        @NotBlank @Size(min = 2, max = 100) String name,
        @NotBlank @Size(max = 255) String baseUrl,
        @Size(max = 500) String description,
        @NotNull @Min(1) @Max(10000) Integer rateLimit
    ) {}

    public record UpdateEnvironmentStatusRequest(
        @NotNull EnvironmentStatus status
    ) {}

    public record EnvironmentDto(
        Long id,
        Long projectId,
        String projectName,
        String name,
        EnvironmentType environmentType,
        String baseUrl,
        String description,
        Integer rateLimit,
        EnvironmentStatus status,
        Instant createdAt,
        Instant updatedAt
    ) {}

    public record CreateApiKeyRequest(
        @NotBlank @Size(min = 2, max = 120) String name,
        @NotNull Long environmentId,
        Instant expiresAt,
        @NotEmpty Set<String> scopes
    ) {}

    public record ApiKeyDto(
        Long id,
        Long projectId,
        String projectName,
        Long environmentId,
        String environmentName,
        EnvironmentType environmentType,
        String name,
        String keyPrefix,
        String maskedKey,
        ApiKeyStatus status,
        Instant expiresAt,
        Instant lastUsedAt,
        String createdByName,
        Set<String> scopes,
        Instant createdAt
    ) {}

    public record CreateApiKeyResponse(
        ApiKeyDto apiKey,
        String rawKey
    ) {}

    public record AddMemberRequest(
        @NotBlank @Email String email,
        @NotNull Role role
    ) {}

    public record UpdateMemberRoleRequest(
        @NotNull Role role
    ) {}

    public record ProjectMemberDto(
        Long id,
        Long projectId,
        Long userId,
        String fullName,
        String email,
        Role role,
        Instant assignedAt
    ) {}

    public record OverviewAnalyticsDto(
        long totalProjects,
        long activeEnvironments,
        long activeApiKeys,
        long totalRequests,
        long successfulRequests,
        long failedRequests,
        double averageResponseTimeMs,
        double successRatePercent,
        List<DailyRequestDto> requestsPerDay,
        List<StatusDistributionDto> statusDistribution,
        List<EndpointStatDto> topEndpoints,
        List<EnvironmentStatDto> environmentUsage
    ) {}

    public record DailyRequestDto(String date, long total, long success) {}
    public record StatusDistributionDto(int statusCode, long count) {}
    public record EndpointStatDto(String endpoint, long count, double avgResponseTimeMs) {}
    public record EnvironmentStatDto(String environmentType, long total, long success) {}

    public record UsageLogDto(
        Long id,
        String requestId,
        Long projectId,
        String projectName,
        Long environmentId,
        String environmentName,
        String environmentType,
        String maskedApiKey,
        String httpMethod,
        String endpoint,
        Integer statusCode,
        Long responseTimeMs,
        Boolean success,
        String errorCategory,
        Instant createdAt
    ) {}

    public record AuditLogDto(
        Long id,
        Long actorUserId,
        String actorName,
        String actorEmail,
        Long projectId,
        String projectName,
        String action,
        String resourceType,
        String resourceId,
        String description,
        Instant createdAt
    ) {}

    public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages
    ) {}
}
