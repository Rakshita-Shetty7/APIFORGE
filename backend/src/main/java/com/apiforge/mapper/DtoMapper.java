package com.apiforge.mapper;

import com.apiforge.dto.AuthDtos.UserDto;
import com.apiforge.dto.ManagementDtos.*;
import com.apiforge.entity.*;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

@Component
public class DtoMapper {
    public UserDto toUserDto(User u) {
        return new UserDto(u.getId(), u.getFullName(), u.getEmail(), u.getGlobalRole(), u.getStatus().name());
    }

    public ProjectDto toProjectDto(Project p, Role currentUserRole, long envCount, long keyCount) {
        return new ProjectDto(
                p.getId(),
                p.getName(),
                p.getSlug(),
                p.getDescription(),
                p.getOwner().getId(),
                p.getOwner().getFullName(),
                p.getStatus(),
                currentUserRole,
                envCount,
                keyCount,
                p.getCreatedAt(),
                p.getUpdatedAt()
        );
    }

    public EnvironmentDto toEnvironmentDto(Environment e) {
        return new EnvironmentDto(
                e.getId(),
                e.getProject().getId(),
                e.getProject().getName(),
                e.getName(),
                e.getEnvironmentType(),
                e.getBaseUrl(),
                e.getDescription(),
                e.getRateLimit(),
                e.getStatus(),
                e.getCreatedAt(),
                e.getUpdatedAt()
        );
    }

    public ApiKeyDto toApiKeyDto(ApiKey k) {
        return new ApiKeyDto(
                k.getId(),
                k.getProject().getId(),
                k.getProject().getName(),
                k.getEnvironment().getId(),
                k.getEnvironment().getName(),
                k.getEnvironment().getEnvironmentType(),
                k.getName(),
                k.getKeyPrefix(),
                k.getKeyPrefix() + "_••••••••",
                k.getStatus(),
                k.getExpiresAt(),
                k.getLastUsedAt(),
                k.getCreatedBy().getFullName(),
                k.getScopes().stream().map(ApiKeyScope::getScope).collect(Collectors.toSet()),
                k.getCreatedAt()
        );
    }

    public ProjectMemberDto toMemberDto(ProjectMember m) {
        return new ProjectMemberDto(
                m.getId(),
                m.getProject().getId(),
                m.getUser().getId(),
                m.getUser().getFullName(),
                m.getUser().getEmail(),
                m.getRole(),
                m.getAssignedAt()
        );
    }

    public UsageLogDto toUsageLogDto(ApiUsageLog l) {
        return new UsageLogDto(
                l.getId(),
                l.getRequestId(),
                l.getProject() != null ? l.getProject().getId() : null,
                l.getProject() != null ? l.getProject().getName() : null,
                l.getEnvironment() != null ? l.getEnvironment().getId() : null,
                l.getEnvironment() != null ? l.getEnvironment().getName() : null,
                l.getEnvironment() != null ? l.getEnvironment().getEnvironmentType().name() : null,
                l.getApiKey() != null ? l.getApiKey().getKeyPrefix() + "_••••" : null,
                l.getHttpMethod(),
                l.getEndpoint(),
                l.getStatusCode(),
                l.getResponseTimeMs(),
                l.getSuccess(),
                l.getErrorCategory(),
                l.getCreatedAt()
        );
    }

    public AuditLogDto toAuditLogDto(AuditLog a) {
        return new AuditLogDto(
                a.getId(),
                a.getActorUser() != null ? a.getActorUser().getId() : null,
                a.getActorUser() != null ? a.getActorUser().getFullName() : "System",
                a.getActorUser() != null ? a.getActorUser().getEmail() : "system@apiforge.local",
                a.getProject() != null ? a.getProject().getId() : null,
                a.getProject() != null ? a.getProject().getName() : null,
                a.getAction(),
                a.getResourceType(),
                a.getResourceId(),
                a.getDescription(),
                a.getCreatedAt()
        );
    }
}
