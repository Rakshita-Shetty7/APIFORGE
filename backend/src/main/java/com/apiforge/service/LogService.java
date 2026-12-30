package com.apiforge.service;

import com.apiforge.dto.ManagementDtos.*;
import com.apiforge.entity.*;
import com.apiforge.exception.ResourceNotFoundException;
import com.apiforge.mapper.DtoMapper;
import com.apiforge.repository.ApiUsageLogRepository;
import com.apiforge.repository.AuditLogRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class LogService {
    private final ApiUsageLogRepository usageLogRepository;
    private final AuditLogRepository auditLogRepository;
    private final AccessControlService accessControl;
    private final DtoMapper mapper;

    public LogService(ApiUsageLogRepository usageLogRepository, AuditLogRepository auditLogRepository,
                      AccessControlService accessControl, DtoMapper mapper) {
        this.usageLogRepository = usageLogRepository;
        this.auditLogRepository = auditLogRepository;
        this.accessControl = accessControl;
        this.mapper = mapper;
    }

    public PageResponse<UsageLogDto> getRequestLogs(
            Long projectId,
            EnvironmentType environmentType,
            String method,
            Integer statusCode,
            String search,
            Instant from,
            Instant to,
            int page,
            int size) {
        User user = accessControl.getCurrentUser();
        if (projectId != null) {
            accessControl.requireProjectRead(user, projectId);
        }

        Specification<ApiUsageLog> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (projectId != null) {
                predicates.add(cb.equal(root.get("project").get("id"), projectId));
            }
            if (environmentType != null) {
                predicates.add(cb.equal(root.get("environment").get("environmentType"), environmentType));
            }
            if (method != null && !method.isBlank()) {
                predicates.add(cb.equal(cb.upper(root.get("httpMethod")), method.toUpperCase()));
            }
            if (statusCode != null) {
                predicates.add(cb.equal(root.get("statusCode"), statusCode));
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("endpoint")), pattern),
                        cb.like(cb.lower(root.get("requestId")), pattern)
                ));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<ApiUsageLog> result = usageLogRepository.findAll(
                spec, PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "createdAt")));
        return new PageResponse<>(
                result.getContent().stream().map(mapper::toUsageLogDto).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    public UsageLogDto getRequestLogById(Long id) {
        User user = accessControl.getCurrentUser();
        ApiUsageLog log = usageLogRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Request log not found: " + id));
        if (log.getProject() != null) {
            accessControl.requireProjectRead(user, log.getProject().getId());
        }
        return mapper.toUsageLogDto(log);
    }

    public String exportCsv(Long projectId) {
        PageResponse<UsageLogDto> logs = getRequestLogs(projectId, null, null, null, null, null, null, 0, 500);
        StringBuilder sb = new StringBuilder("RequestId,Timestamp,Method,Endpoint,Project,Environment,ApiKey,StatusCode,ResponseTimeMs,Success,ErrorCategory\n");
        for (UsageLogDto l : logs.content()) {
            sb.append(csv(l.requestId())).append(',')
              .append(csv(String.valueOf(l.createdAt()))).append(',')
              .append(csv(l.httpMethod())).append(',')
              .append(csv(l.endpoint())).append(',')
              .append(csv(l.projectName())).append(',')
              .append(csv(l.environmentType())).append(',')
              .append(csv(l.maskedApiKey())).append(',')
              .append(l.statusCode()).append(',')
              .append(l.responseTimeMs()).append(',')
              .append(l.success()).append(',')
              .append(csv(l.errorCategory())).append('\n');
        }
        return sb.toString();
    }

    public PageResponse<AuditLogDto> getAuditLogs(Long projectId, int page, int size) {
        User user = accessControl.getCurrentUser();
        if (projectId != null) {
            accessControl.requireProjectRead(user, projectId);
        }
        Page<AuditLog> result = projectId != null
                ? auditLogRepository.findByProjectIdOrderByCreatedAtDesc(projectId, PageRequest.of(page, Math.min(size, 100)))
                : auditLogRepository.findByOrderByCreatedAtDesc(PageRequest.of(page, Math.min(size, 100)));
        return new PageResponse<>(
                result.getContent().stream().map(mapper::toAuditLogDto).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    private String csv(String v) {
        if (v == null) return "";
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }
}
