# APIForge Security Model

> **Disclaimer**: APIForge is an educational API management platform designed for engineering demonstration and interviews, not a commercial production API gateway.

## Dual Authentication Model
1. **Dashboard Users (`/api/**`)**: Stateless JWT (`HS256`) issued on `/api/auth/login` or `/api/auth/register`. Passwords hashed with BCrypt. Public registration always assigns `VIEWER` role (never `ADMIN`).
2. **Programmatic API Consumers (`/gateway/**`)**: `X-API-Key` header (`af_<env>_<publicId>_<secret>`). Generated via `java.security.SecureRandom`. Only the public `keyPrefix` and `SHA-256` hex digest are stored in PostgreSQL.

## JWT Storage Trade-off
The frontend stores the JWT in `sessionStorage` (`authSlice.js`).
- **Pros**: Automatically cleared when the browser tab closes; immune to CSRF attacks since tokens are sent via `Authorization: Bearer` header rather than cookies.
- **Trade-off**: Accessible to JavaScript in the same origin (XSS risk). Production deployments should mitigate XSS with strict CSP headers or use `HttpOnly; Secure; SameSite=Strict` cookies.

## Authorization & IDOR Prevention
- `AccessControlService` enforces both global role (`ADMIN`, `DEVELOPER`, `VIEWER`) and project membership (`project_members`).
- Attempting to access an unassigned project ID in URLs or API calls returns `HTTP 403 Forbidden`.
- Unauthenticated requests return `HTTP 401 Unauthorized`.

## Rate Limiting
`RateLimiterService` implements a thread-safe in-memory per-API-key fixed-window counter (60s windows). Distributed multi-instance deployments would require shared state (e.g., Redis `INCR` + `EXPIRE`).
