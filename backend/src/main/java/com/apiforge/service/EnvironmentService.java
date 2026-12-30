package com.apiforge.service;

import com.apiforge.audit.AuditService;
import com.apiforge.dto.ManagementDtos.*;
import com.apiforge.entity.*;
import com.apiforge.exception.ConflictException;
import com.apiforge.exception.ResourceNotFoundException;
import com.apiforge.mapper.DtoMapper;
import com.apiforge.repository.EnvironmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class EnvironmentService {
    private final EnvironmentRepository environmentRepository;
    private final AccessControlService accessControl;
    private final AuditService auditService;
    private final DtoMapper mapper;

    public EnvironmentService(EnvironmentRepository environmentRepository, AccessControlService accessControl,
                              AuditService auditService, DtoMapper mapper) {
        this.environmentRepository = environmentRepository;
        this.accessControl = accessControl;
        this.auditService = auditService;
        this.mapper = mapper;
    }

    public List<EnvironmentDto> listByProject(Long projectId) {
        User user = accessControl.getCurrentUser();
        accessControl.requireProjectRead(user, projectId);
        return environmentRepository.findByProjectIdOrderByCreatedAtAsc(projectId)
                .stream().map(mapper::toEnvironmentDto).toList();
    }

    @Transactional
    public EnvironmentDto create(Long projectId, CreateEnvironmentRequest req) {
        User user = accessControl.getCurrentUser();
        accessControl.requireProjectWrite(user, projectId);
        Project project = accessControl.getProjectOrThrow(projectId);

        if (environmentRepository.existsByProjectIdAndEnvironmentType(projectId, req.environmentType())) {
            throw new ConflictException("Environment " + req.environmentType() + " already exists for this project");
        }

        Environment env = new Environment();
        env.setProject(project);
        env.setName(req.name().trim());
        env.setEnvironmentType(req.environmentType());
        env.setBaseUrl(req.baseUrl().trim());
        env.setDescription(req.description());
        env.setRateLimit(req.rateLimit());
        env.setStatus(EnvironmentStatus.ACTIVE);
        env = environmentRepository.save(env);

        auditService.record(user, project, "ENVIRONMENT_CREATED", "ENVIRONMENT", String.valueOf(env.getId()),
                "Created " + env.getEnvironmentType() + " environment '" + env.getName() + "' (rate limit: " + env.getRateLimit() + "/min)");
        return mapper.toEnvironmentDto(env);
    }

    @Transactional
    public EnvironmentDto update(Long envId, UpdateEnvironmentRequest req) {
        User user = accessControl.getCurrentUser();
        Environment env = environmentRepository.findById(envId)
                .orElseThrow(() -> new ResourceNotFoundException("Environment not found: " + envId));
        accessControl.requireProjectWrite(user, env.getProject().getId());

        int oldLimit = env.getRateLimit();
        env.setName(req.name().trim());
        env.setBaseUrl(req.baseUrl().trim());
        env.setDescription(req.description());
        env.setRateLimit(req.rateLimit());
        env = environmentRepository.save(env);

        String action = oldLimit != req.rateLimit() ? "RATE_LIMIT_UPDATED" : "ENVIRONMENT_UPDATED";
        auditService.record(user, env.getProject(), action, "ENVIRONMENT", String.valueOf(env.getId()),
                "Updated environment '" + env.getName() + "' (rate limit: " + env.getRateLimit() + "/min)");
        return mapper.toEnvironmentDto(env);
    }

    @Transactional
    public EnvironmentDto updateStatus(Long envId, UpdateEnvironmentStatusRequest req) {
        User user = accessControl.getCurrentUser();
        Environment env = environmentRepository.findById(envId)
                .orElseThrow(() -> new ResourceNotFoundException("Environment not found: " + envId));
        accessControl.requireProjectWrite(user, env.getProject().getId());

        env.setStatus(req.status());
        env = environmentRepository.save(env);

        auditService.record(user, env.getProject(), "ENVIRONMENT_STATUS_CHANGED", "ENVIRONMENT", String.valueOf(env.getId()),
                "Changed environment '" + env.getName() + "' status to " + req.status());
        return mapper.toEnvironmentDto(env);
    }
}
