# Changelog

All notable changes to OpenHCMS are documented in this file. Format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [0.1.0] - 2026-12-25 (Phase 1: Foundation)

### Added
- Complete architecture documentation, full 35+ table Mermaid ER diagram, API specification, installation/deployment/security/development guides, and Apache 2.0 license.
- Repository structure: `backend/`, `frontend/`, `database/migrations/`, `docs/`, `deployment/`.
- Flyway migrations `V1__create_foundation_schema.sql` and `V2__seed_languages_and_rbac.sql` (`languages`, `organizations`, `branches`, `organization_settings`, `users`, `roles`, `permissions`, `user_roles`, `role_permissions`, `refresh_tokens`, `audit_logs`).
- Spring Boot 3.5.16 / Java 21 modular monolith foundation:
  - Consistent `ApiResponse<T>` and `PagedResponse<T>` envelopes.
  - Centralized `GlobalExceptionHandler` with standardized `ErrorCode` enum and correlation IDs.
  - JWT access tokens (`jjwt 0.13.0`), refresh token rotation with reuse detection, BCrypt password hashing, account lockout, logout/revocation, and password change.
  - Permission-based RBAC (`9` system roles, `57` granular permissions) and `TenantContext` / `TenantAccessValidator`.
  - Append-only audit logging service and `GET /api/v1/audit-logs` API.
  - Rate-limiting filter, CORS config, security headers, and OpenAPI/Swagger UI.
  - Secure one-time bootstrap setup API (`/api/v1/setup/status`, `/api/v1/setup/initialize`).
- React 19 + Vite + Tailwind CSS + React Router + Axios frontend:
  - `i18next` multilingual setup (`en`, `mr`, `hi`) with Noto Sans Devanagari fonts and mobile-responsive language selector.
  - Public landing shell, first-run Setup Wizard, Login page, protected Dashboard shell, Audit Logs viewer, and Unauthorized/Not Found views.
  - Axios interceptor with automatic JWT refresh queueing.
- Backend (JUnit 5, Mockito, Spring Boot Test, Spring Security Test, H2 MySQL mode) and Frontend (Vitest, React Testing Library) automated test suites.
- Dockerfiles for backend & frontend, Nginx reverse proxy configuration, and `deployment/docker-compose.yml`.
