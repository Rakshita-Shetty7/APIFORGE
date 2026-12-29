# APIForge API Documentation

Interactive Swagger UI is available at `http://localhost:8080/swagger-ui.html` and OpenAPI JSON at `http://localhost:8080/v3/api-docs`.

## Management Endpoints (JWT Bearer)
- `POST /api/auth/register`, `POST /api/auth/login`, `GET /api/users/me`, `PUT /api/users/me`, `POST /api/users/me/password`
- `GET/POST /api/projects`, `GET/PUT/DELETE /api/projects/{id}`
- `GET/POST /api/projects/{id}/environments`, `PUT /api/environments/{id}`, `PATCH /api/environments/{id}/status`
- `GET/POST /api/projects/{id}/keys`, `GET /api/keys/{id}`, `POST /api/keys/{id}/rotate`, `PATCH /api/keys/{id}/revoke`
- `GET/POST /api/projects/{id}/members`, `PATCH/DELETE /api/projects/{id}/members/{userId}`
- `GET /api/analytics/overview`, `/requests`, `/status-codes`, `/endpoints`, `/environments`
- `GET /api/logs/requests`, `/requests/{id}`, `/export`, `/audit`
- `GET /actuator/health`

## Gateway Sample Endpoints (`X-API-Key`)
- `GET /gateway/{projectId}/{environment}/products` (scope: `read:products`)
- `GET /gateway/{projectId}/{environment}/products/{id}` (scope: `read:products`)
- `GET /gateway/{projectId}/{environment}/users` (scope: `read:users`)
- `GET /gateway/{projectId}/{environment}/status` (scope: `read:status`)
- `POST /gateway/{projectId}/{environment}/echo` (scope: `write:echo`)
