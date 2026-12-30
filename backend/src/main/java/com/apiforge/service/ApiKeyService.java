package com.apiforge.service;

import com.apiforge.audit.AuditService;
import com.apiforge.dto.ManagementDtos.*;
import com.apiforge.entity.*;
import com.apiforge.exception.ApiException;
import com.apiforge.exception.ResourceNotFoundException;
import com.apiforge.mapper.DtoMapper;
import com.apiforge.repository.ApiKeyRepository;
import com.apiforge.repository.EnvironmentRepository;
import com.apiforge.security.ApiKeyCryptoService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ApiKeyService {
    private final ApiKeyRepository apiKeyRepository;
    private final EnvironmentRepository environmentRepository;
    private final ApiKeyCryptoService cryptoService;
    private final AccessControlService accessControl;
    private final AuditService auditService;
    private final DtoMapper mapper;

    public ApiKeyService(ApiKeyRepository apiKeyRepository, EnvironmentRepository environmentRepository,
                         ApiKeyCryptoService cryptoService, AccessControlService accessControl,
                         AuditService auditService, DtoMapper mapper) {
        this.apiKeyRepository = apiKeyRepository;
        this.environmentRepository = environmentRepository;
        this.cryptoService = cryptoService;
        this.accessControl = accessControl;
        this.auditService = auditService;
        this.mapper = mapper;
    }

    public List<ApiKeyDto> listByProject(Long projectId) {
        User user = accessControl.getCurrentUser();
        accessControl.requireProjectRead(user, projectId);
        return apiKeyRepository.findByProjectIdOrderByCreatedAtDesc(projectId)
                .stream().map(mapper::toApiKeyDto).toList();
    }

    public ApiKeyDto getById(Long keyId) {
        User user = accessControl.getCurrentUser();
        ApiKey key = apiKeyRepository.findById(keyId)
                .orElseThrow(() -> new ResourceNotFoundException("API key not found: " + keyId));
        accessControl.requireProjectRead(user, key.getProject().getId());
        return mapper.toApiKeyDto(key);
    }

    @Transactional
    public CreateApiKeyResponse create(Long projectId, CreateApiKeyRequest req) {
        User user = accessControl.getCurrentUser();
        accessControl.requireProjectWrite(user, projectId);
        Project project = accessControl.getProjectOrThrow(projectId);

        Environment env = environmentRepository.findById(req.environmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Environment not found: " + req.environmentId()));
        if (!env.getProject().getId().equals(projectId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Environment does not belong to this project");
        }

        ApiKeyCryptoService.GeneratedKey generated = cryptoService.generateKey(env.getEnvironmentType());
        ApiKey key = new ApiKey();
        key.setProject(project);
        key.setEnvironment(env);
        key.setName(req.name().trim());
        key.setKeyPrefix(generated.keyPrefix());
        key.setKeyHash(generated.keyHash());
        key.setStatus(ApiKeyStatus.ACTIVE);
        key.setExpiresAt(req.expiresAt());
        key.setCreatedBy(user);
        for (String scope : req.scopes()) {
            key.getScopes().add(new ApiKeyScope(key, scope.trim()));
        }
        key = apiKeyRepository.save(key);

        auditService.record(user, project, "API_KEY_CREATED", "API_KEY", String.valueOf(key.getId()),
                "Generated API key '" + key.getName() + "' (" + key.getKeyPrefix() + ") for " + env.getEnvironmentType());
        return new CreateApiKeyResponse(mapper.toApiKeyDto(key), generated.rawKey());
    }

    @Transactional
    public CreateApiKeyResponse rotate(Long keyId) {
        User user = accessControl.getCurrentUser();
        ApiKey existing = apiKeyRepository.findById(keyId)
                .orElseThrow(() -> new ResourceNotFoundException("API key not found: " + keyId));
        accessControl.requireProjectWrite(user, existing.getProject().getId());

        existing.setStatus(ApiKeyStatus.REVOKED);
        apiKeyRepository.save(existing);

        ApiKeyCryptoService.GeneratedKey generated = cryptoService.generateKey(existing.getEnvironment().getEnvironmentType());
        ApiKey rotated = new ApiKey();
        rotated.setProject(existing.getProject());
        rotated.setEnvironment(existing.getEnvironment());
        rotated.setName(existing.getName());
        rotated.setKeyPrefix(generated.keyPrefix());
        rotated.setKeyHash(generated.keyHash());
        rotated.setStatus(ApiKeyStatus.ACTIVE);
        rotated.setExpiresAt(existing.getExpiresAt());
        rotated.setCreatedBy(user);
        rotated.setScopes(existing.getScopes().stream()
                .map(s -> new ApiKeyScope(rotated, s.getScope()))
                .collect(Collectors.toSet()));
        ApiKey saved = apiKeyRepository.save(rotated);

        auditService.record(user, existing.getProject(), "API_KEY_ROTATED", "API_KEY", String.valueOf(saved.getId()),
                "Rotated API key '" + existing.getName() + "' (revoked " + existing.getKeyPrefix() + ", issued " + saved.getKeyPrefix() + ")");
        return new CreateApiKeyResponse(mapper.toApiKeyDto(saved), generated.rawKey());
    }

    @Transactional
    public ApiKeyDto revoke(Long keyId) {
        User user = accessControl.getCurrentUser();
        ApiKey key = apiKeyRepository.findById(keyId)
                .orElseThrow(() -> new ResourceNotFoundException("API key not found: " + keyId));
        accessControl.requireProjectWrite(user, key.getProject().getId());

        key.setStatus(ApiKeyStatus.REVOKED);
        key = apiKeyRepository.save(key);

        auditService.record(user, key.getProject(), "API_KEY_REVOKED", "API_KEY", String.valueOf(key.getId()),
                "Revoked API key '" + key.getName() + "' (" + key.getKeyPrefix() + ")");
        return mapper.toApiKeyDto(key);
    }
}
