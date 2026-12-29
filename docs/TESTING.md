# APIForge Testing Guide

## Backend (JUnit 5 + Mockito + Spring Boot Test)
```bash
cd apiforge/backend
mvn test
```
Covers `ApiKeyCryptoServiceTest`, `RateLimiterServiceTest` (20 concurrent threads), and `ApiForgeIntegrationTest` (auth, 401/403 RBAC, project/environment/key lifecycle, gateway 200, missing scope 403, rate limit 429, revocation 401, analytics, audit logs).

## Frontend (Jest + React Testing Library)
```bash
cd apiforge/frontend
npm test
```
Covers login validation, role-based button visibility, masked key display, key creation dialog, and dashboard loading/error states.

## End-to-End (Cypress)
Start backend + frontend, then run:
```bash
cd apiforge/frontend
npx cypress run
```
