# APIForge — Final-Year Engineering Interview Guide

## Elevator Pitches
- **30-Second Intro**: "I built **APIForge**, a full-stack Developer API Management Platform using React, Spring Boot 3, and PostgreSQL. It lets engineering teams organize APIs into projects and isolated environments, issue cryptographically hashed API keys with scopes and rate limits, test live endpoints in a built-in playground, and monitor real-time request telemetry and audit logs with strict role-based access control."
- **2-Minute Explanation**: Explain the dual-auth architecture (`JwtAuthenticationFilter` for dashboard users vs. `ApiKeyGatewayFilter` for programmatic `X-API-Key` consumers), the 8-table PostgreSQL schema managed by Flyway, thread-safe per-key fixed-window rate limiting, and resource-level RBAC (`ADMIN`, `DEVELOPER`, `VIEWER`) enforced in `AccessControlService`.
- **5-Minute Demo**: See [DEMO_SCRIPT.md](./DEMO_SCRIPT.md).

---

## Core Concepts Explained Simply (with Source References)
- **What APIForge is & what problem it solves**: Centralizes API key lifecycle, environment isolation, rate limiting, and usage analytics so teams don't hardcode shared secrets.
- **API Management vs. API Gateway**: Management = control plane (`/api/**` projects, keys, RBAC, analytics). Gateway = data plane (`/gateway/**` key auth, rate limiting, routing, telemetry).
- **Authentication vs. Authorization**: AuthN = verifying identity (`JwtAuthenticationFilter.java`, `ApiKeyGatewayFilter.java`). AuthZ = verifying permissions (`AccessControlService.java`).
- **JWT vs. API Keys**: JWT identifies human dashboard users with short-lived signed claims (`JwtService.java`). API keys identify programmatic clients scoped to a project, environment, and endpoint scopes (`ApiKeyCryptoService.java`).
- **Spring Security Filter Chain**: `SecurityConfig.java` registers `ApiKeyGatewayFilter` and `JwtAuthenticationFilter` before `UsernamePasswordAuthenticationFilter` in stateless mode.

---

## 40+ Technical Interview Questions & Answers

1. **What is REST?** Architectural style using stateless HTTP requests and standard verbs (`GET`, `POST`, `PUT`, `PATCH`, `DELETE`) on resource URIs (`ProjectController.java`).
2. **Difference between PUT and PATCH?** `PUT` replaces a resource (`PUT /api/environments/{id}`); `PATCH` applies a partial update (`PATCH /api/keys/{id}/revoke`).
3. **HTTP 401 vs 403?** `401 Unauthorized` means missing/invalid credentials; `403 Forbidden` means authenticated but lacking permission (`SecurityConfig.java`, `AccessControlService.java`).
4. **How are API keys generated?** `ApiKeyCryptoService.generateKey()` uses `java.security.SecureRandom` to generate a 6-byte public prefix (`af_dev_<id>`) and 24-byte secret.
5. **Why hash API keys instead of storing plaintext?** If the database is leaked, attackers cannot use SHA-256 hashes to call `/gateway/**`.
6. **Why use a `key_prefix` column?** Allows an O(1) indexed lookup (`findByKeyPrefix`) before running constant-time `MessageDigest.isEqual()` verification (`ApiKeyGatewayFilter.java`).
7. **Why SHA-256 for API keys but BCrypt for user passwords?** Passwords have low entropy so they need slow salted BCrypt; API keys have 192 bits of `SecureRandom` entropy so fast SHA-256 is secure and avoids CPU bottleneck on every API call.
8. **How are revoked API keys rejected?** `ApiKeyGatewayFilter` checks `apiKey.getStatus() == ApiKeyStatus.REVOKED` and immediately returns `401` and logs `REVOKED_API_KEY`.
9. **How is environment isolation enforced?** `ApiKeyGatewayFilter` verifies `apiKey.getProject().getId()` and `apiKey.getEnvironment().getId()` match the URL path; mismatches return `403 ENVIRONMENT_MISMATCH`.
10. **How are endpoint scopes enforced?** `ApiKeyGatewayFilter.resolveRequiredScope()` maps `/products` -> `read:products`, `/echo` -> `write:echo`, etc., and checks `api_key_scopes`.
11. **How does rate limiting work?** `RateLimiterService` maintains a `ConcurrentHashMap<Long, WindowCounter>` keyed by `apiKeyId` with 60-second epoch-minute windows.
12. **Fixed-window vs. Token-bucket?** Fixed-window resets at minute boundaries (simple, O(1) memory, slight boundary burst); token-bucket smooths bursts using refill rate + capacity.
13. **How do you handle concurrent rate-limit requests?** `RateLimiterService` synchronizes on the per-key `WindowCounter` and uses `AtomicInteger` (`RateLimiterServiceTest.java` verifies 20 concurrent threads).
14. **What happens when rate limit is exceeded?** Returns `HTTP 429`, `Retry-After` header, JSON error body, and records `RATE_LIMIT_EXCEEDED` in `api_usage_logs`.
15. **Would this rate limiter work across multiple backend instances?** No, in-memory `ConcurrentHashMap` is per-JVM. Distributed deployments require Redis atomic `INCR` + `EXPIRE`.
16. **How is IDOR prevented?** `AccessControlService.getEffectiveRole()` checks `project_members` for every project-scoped request; non-members get `403`.
17. **Why can't public registration create an ADMIN?** `AuthService.register()` hardcodes `Role.VIEWER` regardless of request input.
18. **How does Spring Security filter chain work?** Requests pass through `ApiKeyGatewayFilter` (for `/gateway/**`) and `JwtAuthenticationFilter` (for `/api/**`) before reaching controllers.
19. **Filter vs. Interceptor?** Servlet `OncePerRequestFilter` runs before Spring MVC dispatch and can short-circuit unauthenticated requests (ideal for security); `HandlerInterceptor` runs inside DispatcherServlet.
20. **Why constructor injection?** Guarantees immutable dependencies, easier unit testing without reflection, and fails fast on missing beans.
21. **Why use Java `record` DTOs instead of returning JPA entities?** Prevents leaking `passwordHash` or `keyHash`, avoids Hibernate lazy-loading/infinite JSON recursion (`AuthDtos.java`, `ManagementDtos.java`).
22. **How is global exception handling implemented?** `GlobalExceptionHandler` (`@RestControllerAdvice`) maps `ApiException`, `BadCredentialsException`, `AccessDeniedException`, and `MethodArgumentNotValidException` to consistent JSON.
23. **Why `@Transactional` in `ApiKeyService.rotate()`?** Ensures revoking the old key, saving the new key, and writing the audit log succeed or roll back atomically.
24. **How does Flyway help?** Versioned SQL migrations (`V1__init_schema.sql`) keep PostgreSQL schema reproducible across dev, test, and Docker.
25. **Why `hibernate.ddl-auto: validate` in `application.yml`?** Ensures JPA entities strictly match the Flyway-managed PostgreSQL schema at startup.
26. **What indexes did you add and why?** Indexes on `api_keys(key_prefix)`, `api_usage_logs(project_id, created_at DESC)`, `audit_logs(project_id, created_at DESC)` speed up gateway auth and dashboard queries.
27. **How is safe deletion handled for projects?** `ProjectService.archiveOrDeleteProject()` sets `status = ARCHIVED` instead of `DELETE`, preserving `api_usage_logs` and `audit_logs` for compliance.
28. **How does usage tracking work without slowing down responses?** `ApiKeyGatewayFilter` measures `System.nanoTime()` around `filterChain.doFilter()` and persists `ApiUsageLog` in `finally`.
29. **How do you prevent secrets from leaking in logs?** `ApiUsageLog` stores only `api_key_id` (displayed as `keyPrefix + "_••••"`), never `X-API-Key` headers or raw secrets.
30. **What is the difference between `api_usage_logs` and `audit_logs`?** `api_usage_logs` tracks data-plane API traffic; `audit_logs` tracks control-plane admin/security actions (`AuditService.java`).
31. **How does the React frontend manage auth state?** Redux Toolkit `authSlice.js` stores JWT in `sessionStorage` and clears all state on `logout()`.
32. **What is the security trade-off of `sessionStorage` for JWT?** Immune to CSRF (unlike cookies), cleared on tab close, but vulnerable to XSS; mitigated by React escaping and strict input validation.
33. **How does the API Playground avoid leaking keys?** `PlaygroundPage.jsx` keeps the `X-API-Key` in local component state only and strips it from `history`.
34. **How does `apiClient` attach JWTs?** Axios request interceptor in `client.js` reads `apiforge_token` and sets `Authorization: Bearer <token>`.
35. **How does frontend RBAC work?** `ProjectsPage.jsx`, `ApiKeysPage.jsx`, `TeamPage.jsx` hide write buttons for `VIEWER`, while backend `AccessControlService` enforces `403`.
36. **Unit test vs. Integration test?** `RateLimiterServiceTest` tests one class in isolation; `ApiForgeIntegrationTest` boots Spring context + MockMvc to test the full HTTP-to-DB flow.
37. **How does `OverviewPage` handle loading and errors?** Shows animated skeleton cards (`data-testid="overview-skeleton"`) during fetch and an accessible `role="alert"` banner on failure.
38. **How does CSV export work?** `LogController.exportCsv()` streams `text/csv` with `Content-Disposition: attachment` and properly escaped fields.
39. **What are the current limitations of APIForge?** Single-instance in-memory rate limiter, simulated `/gateway/**` endpoints (no arbitrary external reverse proxy), dev-only seeded accounts.
40. **How would you scale APIForge for production?** Move rate limiting to Redis, emit usage logs asynchronously via Kafka/queue, add `HttpOnly` cookie refresh tokens, and deploy behind an Envoy/Nginx edge proxy.
