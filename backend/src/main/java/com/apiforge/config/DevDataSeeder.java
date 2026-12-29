package com.apiforge.config;

import com.apiforge.entity.*;
import com.apiforge.repository.*;
import com.apiforge.security.ApiKeyCryptoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Random;

@Component
@Profile("dev")
public class DevDataSeeder implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;
    private final EnvironmentRepository environmentRepository;
    private final ApiKeyRepository apiKeyRepository;
    private final ProjectMemberRepository memberRepository;
    private final ApiUsageLogRepository usageLogRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final ApiKeyCryptoService cryptoService;

    public DevDataSeeder(UserRepository userRepository, ProjectRepository projectRepository,
                         EnvironmentRepository environmentRepository, ApiKeyRepository apiKeyRepository,
                         ProjectMemberRepository memberRepository, ApiUsageLogRepository usageLogRepository,
                         AuditLogRepository auditLogRepository, PasswordEncoder passwordEncoder,
                         ApiKeyCryptoService cryptoService) {
        this.userRepository = userRepository;
        this.projectRepository = projectRepository;
        this.environmentRepository = environmentRepository;
        this.apiKeyRepository = apiKeyRepository;
        this.memberRepository = memberRepository;
        this.usageLogRepository = usageLogRepository;
        this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.cryptoService = cryptoService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }
        seedAll();
    }

    @Transactional
    public void seedAll() {
        User admin = createUser("Alex Rivera", "admin@apiforge.demo", "Demo@12345", Role.ADMIN);
        User developer = createUser("Maya Chen", "developer@apiforge.demo", "Demo@12345", Role.DEVELOPER);
        User viewer = createUser("Jordan Patel", "viewer@apiforge.demo", "Demo@12345", Role.VIEWER);

        Project payments = createProject("Payments API", "payments-api",
                "Core payment processing, refunds, and webhook verification service.", admin);
        Project usersApi = createProject("User Management API", "user-management-api",
                "Identity, profile directory, and role assignment endpoints.", admin);
        Project catalog = createProject("Product Catalog API", "product-catalog-api",
                "Searchable product inventory, pricing tiers, and stock availability.", admin);

        // Assign Developer & Viewer to sample projects (leave Payments unassigned for Viewer to test project-level isolation)
        assignMember(payments, developer, Role.DEVELOPER);
        assignMember(usersApi, developer, Role.DEVELOPER);
        assignMember(usersApi, viewer, Role.VIEWER);
        assignMember(catalog, developer, Role.DEVELOPER);
        assignMember(catalog, viewer, Role.VIEWER);

        List<Project> projects = List.of(payments, usersApi, catalog);
        Random rng = new Random(42);
        String[] endpoints = {"/products", "/products/101", "/users", "/status", "/echo"};
        String[] methods = {"GET", "GET", "GET", "GET", "POST"};
        int[] statuses = {200, 200, 200, 200, 200, 200, 201, 401, 403, 429, 500};

        for (Project p : projects) {
            Environment dev = createEnv(p, "Development", EnvironmentType.DEVELOPMENT,
                    "http://localhost:8080/gateway/" + p.getId() + "/development", "Local & integration testing", 60);
            Environment stg = createEnv(p, "Staging", EnvironmentType.STAGING,
                    "http://localhost:8080/gateway/" + p.getId() + "/staging", "Pre-release QA validation", 100);
            Environment prod = createEnv(p, "Production", EnvironmentType.PRODUCTION,
                    "http://localhost:8080/gateway/" + p.getId() + "/production", "Simulated production gateway", 100);

            ApiKey devKey = createSampleKey(p, dev, p.getName() + " Dev Key", admin);
            ApiKey stgKey = createSampleKey(p, stg, p.getName() + " Staging Key", developer);
            ApiKey prodKey = createSampleKey(p, prod, p.getName() + " Prod Key", admin);

            recordAudit(admin, p, "PROJECT_CREATED", "PROJECT", String.valueOf(p.getId()),
                    "Initialized project '" + p.getName() + "' with 3 environments");
            recordAudit(admin, p, "API_KEY_CREATED", "API_KEY", String.valueOf(devKey.getId()),
                    "Issued development key " + devKey.getKeyPrefix());

            List<Environment> envs = List.of(dev, stg, prod);
            List<ApiKey> keys = List.of(devKey, stgKey, prodKey);

            // Seed 30 usage logs per project over the last 6 days
            for (int i = 0; i < 30; i++) {
                int envIdx = i % 3;
                Environment e = envs.get(envIdx);
                ApiKey k = keys.get(envIdx);
                int epIdx = rng.nextInt(endpoints.length);
                int status = statuses[rng.nextInt(statuses.length)];
                if (status == 201 && !methods[epIdx].equals("POST")) status = 200;

                ApiUsageLog logEntry = new ApiUsageLog();
                logEntry.setProject(p);
                logEntry.setEnvironment(e);
                logEntry.setApiKey(k);
                logEntry.setRequestId("req_seed_" + p.getId() + "_" + i);
                logEntry.setHttpMethod(methods[epIdx]);
                logEntry.setEndpoint("/gateway/" + p.getId() + "/" + e.getEnvironmentType().name().toLowerCase() + endpoints[epIdx]);
                logEntry.setStatusCode(status);
                logEntry.setResponseTimeMs(12L + rng.nextInt(140));
                logEntry.setSuccess(status >= 200 && status < 400);
                logEntry.setErrorCategory(status >= 400 ? "HTTP_" + status : null);
                logEntry.setCreatedAt(Instant.now().minus(rng.nextInt(6), ChronoUnit.DAYS).minus(rng.nextInt(12), ChronoUnit.HOURS));
                usageLogRepository.save(logEntry);
            }
        }

        log.info("APIForge dev seed data initialized: 3 demo users, 3 projects, 9 environments, 9 API keys, 90 usage logs.");
    }

    private User createUser(String name, String email, String rawPassword, Role role) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(rawPassword));
        u.setGlobalRole(role);
        u.setStatus(UserStatus.ACTIVE);
        return userRepository.save(u);
    }

    private Project createProject(String name, String slug, String desc, User owner) {
        Project p = new Project();
        p.setName(name);
        p.setSlug(slug);
        p.setDescription(desc);
        p.setOwner(owner);
        p.setStatus(ProjectStatus.ACTIVE);
        return projectRepository.save(p);
    }

    private Environment createEnv(Project p, String name, EnvironmentType type, String baseUrl, String desc, int rateLimit) {
        Environment e = new Environment();
        e.setProject(p);
        e.setName(name);
        e.setEnvironmentType(type);
        e.setBaseUrl(baseUrl);
        e.setDescription(desc);
        e.setRateLimit(rateLimit);
        e.setStatus(EnvironmentStatus.ACTIVE);
        return environmentRepository.save(e);
    }

    private ApiKey createSampleKey(Project p, Environment e, String name, User creator) {
        ApiKeyCryptoService.GeneratedKey gen = cryptoService.generateKey(e.getEnvironmentType());
        ApiKey k = new ApiKey();
        k.setProject(p);
        k.setEnvironment(e);
        k.setName(name);
        k.setKeyPrefix(gen.keyPrefix());
        k.setKeyHash(gen.keyHash());
        k.setStatus(ApiKeyStatus.ACTIVE);
        k.setCreatedBy(creator);
        k.setLastUsedAt(Instant.now().minus(1, ChronoUnit.HOURS));
        for (String scope : List.of("read:products", "read:users", "read:status", "write:echo")) {
            k.getScopes().add(new ApiKeyScope(k, scope));
        }
        return apiKeyRepository.save(k);
    }

    private void assignMember(Project p, User u, Role role) {
        ProjectMember m = new ProjectMember();
        m.setProject(p);
        m.setUser(u);
        m.setRole(role);
        memberRepository.save(m);
    }

    private void recordAudit(User actor, Project p, String action, String type, String id, String desc) {
        AuditLog a = new AuditLog();
        a.setActorUser(actor);
        a.setProject(p);
        a.setAction(action);
        a.setResourceType(type);
        a.setResourceId(id);
        a.setDescription(desc);
        auditLogRepository.save(a);
    }
}
