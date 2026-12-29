# APIForge Architecture

## High-Level System Architecture
APIForge uses a clean, layered monolithic architecture:
- **Frontend**: React 18 + Vite + Tailwind CSS + Redux Toolkit + Recharts (`apiforge/frontend`).
- **Backend**: Spring Boot 3.4 + Spring Security + Spring Data JPA + Flyway (`apiforge/backend`).
- **Database**: PostgreSQL 16 (`apiforge`).

```mermaid
flowchart LR
    Browser["React SPA (Vite)"] -->|JWT Bearer| SpringSec["Spring Security Filter Chain"]
    Client["API Consumer / Playground"] -->|X-API-Key| GatewayFilter["ApiKeyGatewayFilter"]
    SpringSec --> Controllers["REST Controllers (/api/**)"]
    GatewayFilter --> RateLimiter["RateLimiterService (Fixed Window)"]
    RateLimiter --> GatewayCtrl["GatewayController (/gateway/**)"]
    Controllers --> Services["Service Layer + AccessControlService"]
    Services --> JPA["Spring Data JPA"]
    GatewayFilter --> UsageLogs["ApiUsageLogRepository"]
    JPA --> PG[("PostgreSQL 16")]
    UsageLogs --> PG
```

## Request Lifecycle (Gateway Consumption)
1. Client sends `GET /gateway/{projectId}/{environment}/products` with `X-API-Key`.
2. `ApiKeyGatewayFilter` generates a unique `X-Request-Id` and starts a nanosecond timer.
3. Extracts `keyPrefix` (`af_<env>_<publicId>`) and fetches `ApiKey` from PostgreSQL.
4. Verifies SHA-256 hash using `MessageDigest.isEqual` (constant-time).
5. Validates status (`ACTIVE`), expiration, project/environment scope, and endpoint scope.
6. Enforces per-key per-minute rate limit via `RateLimiterService`; returns `429` + `Retry-After` if exceeded.
7. Delegates to `GatewayController`, records `ApiUsageLog` in PostgreSQL, and returns response.
