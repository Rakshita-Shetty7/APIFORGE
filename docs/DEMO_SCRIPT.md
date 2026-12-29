# APIForge 5-Minute Interview Demo Script

1. **Login & Overview (0:45)**: Open `http://localhost:5174`, click **Admin** demo login, show real PostgreSQL KPIs, Requests/Day chart, HTTP Status distribution, and Recent Audit Events.
2. **Project & Environment (1:00)**: Go to **Projects**, create `Orders API`. Go to **Environments**, add `DEVELOPMENT` with rate limit `5` req/min.
3. **API Key Generation (1:00)**: Go to **API Keys**, generate a key with `read:products` scope. Point out the `af_dev_...` format, one-time reveal, and masked table view.
4. **Live Gateway & Rate Limiting (1:15)**: Open **API Playground**, paste the key, call `GET /products` -> `HTTP 200`. Call 5+ times rapidly -> `HTTP 429 Too Many Requests`.
5. **Telemetry & Revocation (0:30)**: Open **Request Logs** (show recorded `200` and `429`), then revoke the key and re-run in Playground -> `HTTP 401`.
6. **RBAC Isolation (0:30)**: Logout, click **Viewer** demo login, show read-only UI and `HTTP 403` protection on write operations.
