# APIForge — Developer API Management Platform
**Build. Secure. Manage. Monitor.**

APIForge is a full-stack Developer API Management Platform built with **React (Vite + Tailwind + Redux Toolkit)**, **Spring Boot 3 (Java 21 + Spring Security + JPA)**, and **PostgreSQL 16 (Flyway)**.

## Features
- **Authentication & RBAC**: JWT authentication, BCrypt passwords, `ADMIN` / `DEVELOPER` / `VIEWER` roles, project-level isolation.
- **Projects & Environments**: Manage API projects with isolated `DEVELOPMENT`, `STAGING`, and `PRODUCTION` environments and per-environment rate limits.
- **API Key Lifecycle**: `SecureRandom` key generation (`af_dev_...`), one-time secret reveal, SHA-256 hashed storage, scopes, expiration, rotation, and instant revocation.
- **Live Gateway & Rate Limiting**: `/gateway/{projectId}/{environment}/...` endpoints with `X-API-Key` filter, thread-safe fixed-window rate limiter (`HTTP 429` + `Retry-After`), and PostgreSQL telemetry.
- **API Playground & Observability**: Postman-style live tester, cURL generator, Recharts analytics dashboard, searchable/filterable request logs with CSV export, and read-only audit logs.

## Architecture
See [docs/ARCHITECTURE.md](./docs/ARCHITECTURE.md) and [docs/DATABASE_DESIGN.md](./docs/DATABASE_DESIGN.md).

## Quick Start (Local)
### 1. Start PostgreSQL
```bash
docker compose up -d postgres
```
*(Or use `POSTGRES_PORT=5433` if port `5432` is already occupied.)*

### 2. Start Backend (Spring Boot)
```bash
cd apiforge/backend
mvn spring-boot:run
```
*(Or run without PostgreSQL/Docker using the in-memory H2 `local` profile: `mvn spring-boot:run "-Dspring-boot.run.profiles=dev,local"`.)*
- Backend API: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Health: `http://localhost:8080/actuator/health`

### 3. Start Frontend (React + Vite)
```bash
cd apiforge/frontend
npm install
npm run dev
```
- Frontend UI: `http://localhost:5174`

## Demo Credentials (`dev` profile only)
| Role | Email | Password |
|---|---|---|
| **ADMIN** | `admin@apiforge.demo` | `Demo@12345` |
| **DEVELOPER** | `developer@apiforge.demo` | `Demo@12345` |
| **VIEWER** | `viewer@apiforge.demo` | `Demo@12345` |

## Testing
```bash
# Backend
cd apiforge/backend && mvn test

# Frontend
cd apiforge/frontend && npm test
```

## Documentation
- [Architecture](./docs/ARCHITECTURE.md)
- [Database Design](./docs/DATABASE_DESIGN.md)
- [API Documentation](./docs/API_DOCUMENTATION.md)
- [Security](./docs/SECURITY.md)
- [Testing](./docs/TESTING.md)
- [Demo Script](./docs/DEMO_SCRIPT.md)
- [Interview Guide (40+ Q&As)](./docs/INTERVIEW_GUIDE.md)
- [Postman Collection](./postman/APIForge.postman_collection.json)
