package com.apiforge.filter;

import com.apiforge.entity.*;
import com.apiforge.ratelimit.RateLimiterService;
import com.apiforge.repository.ApiKeyRepository;
import com.apiforge.repository.ApiUsageLogRepository;
import com.apiforge.repository.EnvironmentRepository;
import com.apiforge.repository.ProjectRepository;
import com.apiforge.security.ApiKeyCryptoService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class ApiKeyGatewayFilter extends OncePerRequestFilter {
    private final ApiKeyCryptoService cryptoService;
    private final ApiKeyRepository apiKeyRepository;
    private final ProjectRepository projectRepository;
    private final EnvironmentRepository environmentRepository;
    private final ApiUsageLogRepository usageLogRepository;
    private final RateLimiterService rateLimiterService;
    private final ObjectMapper objectMapper;

    public ApiKeyGatewayFilter(ApiKeyCryptoService cryptoService, ApiKeyRepository apiKeyRepository,
                               ProjectRepository projectRepository, EnvironmentRepository environmentRepository,
                               ApiUsageLogRepository usageLogRepository, RateLimiterService rateLimiterService,
                               ObjectMapper objectMapper) {
        this.cryptoService = cryptoService;
        this.apiKeyRepository = apiKeyRepository;
        this.projectRepository = projectRepository;
        this.environmentRepository = environmentRepository;
        this.usageLogRepository = usageLogRepository;
        this.rateLimiterService = rateLimiterService;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/gateway/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        long startNs = System.nanoTime();
        String requestId = "req_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        response.setHeader("X-Request-Id", requestId);

        String uri = request.getRequestURI();
        String[] segments = uri.split("/");
        // Expected: /gateway/{projectId}/{environment}/{resource...}
        if (segments.length < 5) {
            writeErrorAndLog(response, requestId, null, null, null, request.getMethod(), uri,
                    400, "INVALID_PATH", "Invalid gateway path. Expected /gateway/{projectId}/{environment}/{resource}", startNs);
            return;
        }

        Long projectId;
        try {
            projectId = Long.parseLong(segments[2]);
        } catch (NumberFormatException e) {
            writeErrorAndLog(response, requestId, null, null, null, request.getMethod(), uri,
                    400, "INVALID_PROJECT_ID", "Project ID must be numeric", startNs);
            return;
        }

        EnvironmentType envType = parseEnvironment(segments[3]);
        if (envType == null) {
            writeErrorAndLog(response, requestId, null, null, null, request.getMethod(), uri,
                    400, "INVALID_ENVIRONMENT", "Environment must be development, staging, or production", startNs);
            return;
        }

        Project project = projectRepository.findById(projectId).orElse(null);
        Environment env = project != null
                ? environmentRepository.findByProjectIdAndEnvironmentType(projectId, envType).orElse(null)
                : null;

        if (project == null || project.getStatus() != ProjectStatus.ACTIVE) {
            writeErrorAndLog(response, requestId, project, env, null, request.getMethod(), uri,
                    404, "PROJECT_NOT_FOUND", "Active project not found", startNs);
            return;
        }
        if (env == null || env.getStatus() != EnvironmentStatus.ACTIVE) {
            writeErrorAndLog(response, requestId, project, env, null, request.getMethod(), uri,
                    404, "ENVIRONMENT_INACTIVE", "Active environment not found for project", startNs);
            return;
        }

        String rawKey = request.getHeader("X-API-Key");
        if (rawKey == null || rawKey.isBlank()) {
            writeErrorAndLog(response, requestId, project, env, null, request.getMethod(), uri,
                    401, "MISSING_API_KEY", "Missing X-API-Key header", startNs);
            return;
        }

        String prefix = cryptoService.extractPrefix(rawKey);
        if (prefix == null) {
            writeErrorAndLog(response, requestId, project, env, null, request.getMethod(), uri,
                    401, "INVALID_API_KEY_FORMAT", "Malformed API key format", startNs);
            return;
        }

        ApiKey apiKey = apiKeyRepository.findByKeyPrefix(prefix).orElse(null);
        if (apiKey == null || !cryptoService.verifyKey(rawKey, apiKey.getKeyHash())) {
            writeErrorAndLog(response, requestId, project, env, null, request.getMethod(), uri,
                    401, "INVALID_API_KEY", "Invalid API key", startNs);
            return;
        }

        if (apiKey.getStatus() == ApiKeyStatus.REVOKED) {
            writeErrorAndLog(response, requestId, project, env, apiKey, request.getMethod(), uri,
                    401, "REVOKED_API_KEY", "API key has been revoked", startNs);
            return;
        }

        if (apiKey.getStatus() == ApiKeyStatus.EXPIRED ||
                (apiKey.getExpiresAt() != null && apiKey.getExpiresAt().isBefore(Instant.now()))) {
            writeErrorAndLog(response, requestId, project, env, apiKey, request.getMethod(), uri,
                    401, "EXPIRED_API_KEY", "API key has expired", startNs);
            return;
        }

        if (!apiKey.getProject().getId().equals(project.getId()) ||
                !apiKey.getEnvironment().getId().equals(env.getId())) {
            writeErrorAndLog(response, requestId, project, env, apiKey, request.getMethod(), uri,
                    403, "ENVIRONMENT_MISMATCH",
                    "API key is not scoped to project " + project.getId() + " / " + env.getEnvironmentType(), startNs);
            return;
        }

        String requiredScope = resolveRequiredScope(segments[4]);
        Set<String> keyScopes = apiKey.getScopes().stream().map(ApiKeyScope::getScope).collect(Collectors.toSet());
        if (!keyScopes.contains("*") && !keyScopes.contains(requiredScope)) {
            writeErrorAndLog(response, requestId, project, env, apiKey, request.getMethod(), uri,
                    403, "INSUFFICIENT_SCOPE",
                    "API key lacks required scope: " + requiredScope, startNs);
            return;
        }

        RateLimiterService.RateLimitResult rl = rateLimiterService.checkAndIncrement(apiKey.getId(), env.getRateLimit());
        response.setHeader("X-RateLimit-Limit", String.valueOf(rl.limit()));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(rl.remaining()));
        if (!rl.allowed()) {
            response.setHeader("Retry-After", String.valueOf(rl.retryAfterSeconds()));
            writeErrorAndLog(response, requestId, project, env, apiKey, request.getMethod(), uri,
                    429, "RATE_LIMIT_EXCEEDED",
                    "Rate limit exceeded (" + rl.limit() + " requests/min). Retry after " + rl.retryAfterSeconds() + "s", startNs);
            return;
        }

        apiKey.setLastUsedAt(Instant.now());
        apiKeyRepository.save(apiKey);

        try {
            filterChain.doFilter(request, response);
        } finally {
            int status = response.getStatus();
            long elapsedMs = Math.max(1L, (System.nanoTime() - startNs) / 1_000_000L);
            boolean success = status >= 200 && status < 400;
            String errCat = success ? null : "HTTP_" + status;
            saveUsageLog(requestId, project, env, apiKey, request.getMethod(), uri, status, elapsedMs, success, errCat);
        }
    }

    private EnvironmentType parseEnvironment(String raw) {
        return switch (raw.toLowerCase()) {
            case "development", "dev" -> EnvironmentType.DEVELOPMENT;
            case "staging", "stg" -> EnvironmentType.STAGING;
            case "production", "prod" -> EnvironmentType.PRODUCTION;
            default -> null;
        };
    }

    private String resolveRequiredScope(String resource) {
        return switch (resource.toLowerCase()) {
            case "products" -> "read:products";
            case "users" -> "read:users";
            case "status" -> "read:status";
            case "echo" -> "write:echo";
            default -> "read:" + resource.toLowerCase();
        };
    }

    private void writeErrorAndLog(HttpServletResponse response, String requestId, Project project, Environment env,
                                  ApiKey apiKey, String method, String uri, int status, String errorCategory,
                                  String message, long startNs) throws IOException {
        long elapsedMs = Math.max(1L, (System.nanoTime() - startNs) / 1_000_000L);
        saveUsageLog(requestId, project, env, apiKey, method, uri, status, elapsedMs, false, errorCategory);

        response.setStatus(status);
        response.setContentType("application/json");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("requestId", requestId);
        body.put("status", status);
        body.put("error", errorCategory);
        body.put("message", message);
        body.put("path", uri);
        response.getWriter().write(objectMapper.writeValueAsString(body));
    }

    private void saveUsageLog(String requestId, Project project, Environment env, ApiKey apiKey,
                              String method, String endpoint, int status, long elapsedMs,
                              boolean success, String errorCategory) {
        ApiUsageLog log = new ApiUsageLog();
        log.setRequestId(requestId);
        log.setProject(project);
        log.setEnvironment(env);
        log.setApiKey(apiKey);
        log.setHttpMethod(method);
        log.setEndpoint(endpoint);
        log.setStatusCode(status);
        log.setResponseTimeMs(elapsedMs);
        log.setSuccess(success);
        log.setErrorCategory(errorCategory);
        usageLogRepository.save(log);
    }
}
