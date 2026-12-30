package com.apiforge.analytics;

import com.apiforge.dto.ManagementDtos.*;
import com.apiforge.entity.*;
import com.apiforge.repository.ApiKeyRepository;
import com.apiforge.repository.ApiUsageLogRepository;
import com.apiforge.repository.EnvironmentRepository;
import com.apiforge.repository.ProjectRepository;
import com.apiforge.service.AccessControlService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class AnalyticsService {
    private final ProjectRepository projectRepository;
    private final EnvironmentRepository environmentRepository;
    private final ApiKeyRepository apiKeyRepository;
    private final ApiUsageLogRepository usageLogRepository;
    private final AccessControlService accessControl;

    public AnalyticsService(ProjectRepository projectRepository, EnvironmentRepository environmentRepository,
                            ApiKeyRepository apiKeyRepository, ApiUsageLogRepository usageLogRepository,
                            AccessControlService accessControl) {
        this.projectRepository = projectRepository;
        this.environmentRepository = environmentRepository;
        this.apiKeyRepository = apiKeyRepository;
        this.usageLogRepository = usageLogRepository;
        this.accessControl = accessControl;
    }

    public OverviewAnalyticsDto getOverview(Long projectId) {
        User user = accessControl.getCurrentUser();
        if (projectId != null) {
            accessControl.requireProjectRead(user, projectId);
        }

        long totalProjects = projectId != null ? 1L : projectRepository.countByStatus(ProjectStatus.ACTIVE);
        long activeEnvs = projectId != null
                ? environmentRepository.findByProjectIdOrderByCreatedAtAsc(projectId).stream().filter(e -> e.getStatus() == EnvironmentStatus.ACTIVE).count()
                : environmentRepository.countByStatus(EnvironmentStatus.ACTIVE);
        long activeKeys = projectId != null
                ? apiKeyRepository.countByProjectIdAndStatus(projectId, ApiKeyStatus.ACTIVE)
                : apiKeyRepository.countByStatus(ApiKeyStatus.ACTIVE);

        long totalReq = projectId != null ? usageLogRepository.countByProjectId(projectId) : usageLogRepository.count();
        long successReq = projectId != null ? usageLogRepository.countByProjectIdAndSuccessTrue(projectId) : usageLogRepository.countBySuccessTrue();
        long failedReq = projectId != null ? usageLogRepository.countByProjectIdAndSuccessFalse(projectId) : usageLogRepository.countBySuccessFalse();
        Double avgResp = projectId != null ? usageLogRepository.averageResponseTimeByProject(projectId) : usageLogRepository.averageResponseTimeAll();
        double avgMs = avgResp != null ? Math.round(avgResp * 10.0) / 10.0 : 0.0;
        double successRate = totalReq > 0 ? Math.round((successReq * 1000.0) / totalReq) / 10.0 : 100.0;

        return new OverviewAnalyticsDto(
                totalProjects,
                activeEnvs,
                activeKeys,
                totalReq,
                successReq,
                failedReq,
                avgMs,
                successRate,
                getRequestsPerDay(projectId),
                getStatusDistribution(projectId),
                getTopEndpoints(projectId),
                getEnvironmentUsage(projectId)
        );
    }

    public List<DailyRequestDto> getRequestsPerDay(Long projectId) {
        List<ApiUsageLog> logs = projectId != null
                ? usageLogRepository.findByProjectIdOrderByCreatedAtAsc(projectId)
                : usageLogRepository.findAllByOrderByCreatedAtAsc();
        Map<String, long[]> buckets = new LinkedHashMap<>();
        for (ApiUsageLog l : logs) {
            String day = l.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate().toString();
            long[] counts = buckets.computeIfAbsent(day, k -> new long[2]);
            counts[0]++;
            if (Boolean.TRUE.equals(l.getSuccess())) counts[1]++;
        }
        return buckets.entrySet().stream()
                .map(e -> new DailyRequestDto(e.getKey(), e.getValue()[0], e.getValue()[1]))
                .toList();
    }

    public List<StatusDistributionDto> getStatusDistribution(Long projectId) {
        List<Object[]> rows = projectId != null
                ? usageLogRepository.countByStatusCodeByProject(projectId)
                : usageLogRepository.countByStatusCodeAll();
        return rows.stream()
                .map(r -> new StatusDistributionDto(((Number) r[0]).intValue(), ((Number) r[1]).longValue()))
                .toList();
    }

    public List<EndpointStatDto> getTopEndpoints(Long projectId) {
        List<Object[]> rows = projectId != null
                ? usageLogRepository.countByEndpointByProject(projectId)
                : usageLogRepository.countByEndpointAll();
        return rows.stream()
                .limit(10)
                .map(r -> new EndpointStatDto(
                        String.valueOf(r[0]),
                        ((Number) r[1]).longValue(),
                        Math.round(((Number) r[2]).doubleValue() * 10.0) / 10.0
                ))
                .toList();
    }

    public List<EnvironmentStatDto> getEnvironmentUsage(Long projectId) {
        List<Object[]> rows = projectId != null
                ? usageLogRepository.countByEnvironmentByProject(projectId)
                : usageLogRepository.countByEnvironmentAll();
        return rows.stream()
                .map(r -> new EnvironmentStatDto(
                        String.valueOf(r[0]),
                        ((Number) r[1]).longValue(),
                        ((Number) r[2]).longValue()
                ))
                .toList();
    }
}
