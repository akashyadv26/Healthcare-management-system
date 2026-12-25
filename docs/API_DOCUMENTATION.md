# OpenHCMS API Documentation

Base URL: `/api/v1`

## 1. Standard Response Envelope

All endpoints return a consistent JSON structure:

### Success Response
```json
{
  "success": true,
  "message": "Operation completed successfully",
  "data": {},
  "timestamp": "2026-12-25T18:00:00Z",
  "correlationId": "c1f8a2b4-..."
}
```

### Error Response
```json
{
  "success": false,
  "message": "Validation failed",
  "error": {
    "code": "VALIDATION_ERROR",
    "details": {
      "email": "must be a well-formed email address"
    }
  },
  "timestamp": "2026-12-25T18:00:00Z",
  "correlationId": "c1f8a2b4-..."
}
```

### Standard Error Codes
| Code | HTTP Status | Description |
| --- | --- | --- |
| `VALIDATION_ERROR` | 400 | Request DTO validation failed |
| `BAD_REQUEST` | 400 | Malformed request or illegal business transition |
| `UNAUTHORIZED` | 401 | Missing, invalid, or expired JWT / credentials |
| `ACCOUNT_LOCKED` | 423 | Account temporarily locked after repeated failed logins |
| `FORBIDDEN` | 403 | Insufficient permission or cross-organization access denied |
| `RESOURCE_NOT_FOUND` | 404 | Requested entity does not exist in accessible scope |
| `CONFLICT` | 409 | Duplicate unique resource (email, org slug, setup already complete) |
| `RATE_LIMIT_EXCEEDED` | 429 | Client exceeded request rate limit |
| `INTERNAL_ERROR` | 500 | Unexpected server error (safe generic message returned) |

Interactive OpenAPI documentation (Swagger UI) is available at `/swagger-ui.html` (OpenAPI JSON at `/v3/api-docs`).

---

## 2. Phase 1 Endpoints (Implemented)

### System Health
- `GET /api/v1/health` — Public lightweight health & deployment metadata (`status`, `version`, `deploymentMode`, `supportedLanguages`).
- `GET /actuator/health` — Spring Boot Actuator health probe.

### One-Time Bootstrap Setup
- `GET /api/v1/setup/status` — Public check returning `{ "initialized": boolean, "setupTokenRequired": boolean }`.
- `POST /api/v1/setup/initialize` — Creates the initial organization, main branch, default settings, and first Platform Administrator. Returns `409 CONFLICT` if already initialized. Accepts optional `setupToken` header/field when `OPENHCMS_SETUP_TOKEN` is configured.

### Authentication & Session Management
- `POST /api/v1/auth/login` — Authenticates email + password (optional `organizationSlug`), issues JWT access token + refresh token.
- `POST /api/v1/auth/refresh` — Rotates refresh token and returns a new access/refresh token pair. Reuse of a revoked token invalidates the entire token family.
- `POST /api/v1/auth/logout` — Revokes the provided refresh token (or all sessions if authenticated with `revokeAll=true`).
- `GET /api/v1/auth/me` — Requires valid Bearer JWT. Returns current user profile, organization summary, branch, roles, and resolved permission codes.
- `POST /api/v1/auth/change-password` — Requires valid Bearer JWT. Verifies current password, updates BCrypt hash, increments `token_version`, revokes active refresh tokens.

### Platform & RBAC Reference (Foundation)
- `GET /api/v1/meta/languages` — Public list of enabled languages (`en`, `mr`, `hi`).
- `GET /api/v1/rbac/roles` — Requires `role:read`. Returns system roles visible in tenant scope (and platform roles for platform admins).
- `GET /api/v1/rbac/permissions` — Requires `role:read`. Returns all registered granular permissions grouped by module.
- `GET /api/v1/audit-logs` — Requires `audit:read`. Paginated, filterable audit logs strictly scoped to the caller's organization (or all orgs for Platform Admin with optional `organizationId` query param).

---

## 3. Planned Endpoints (Phases 2–6)

| Phase | Route Prefix | Modules |
| --- | --- | --- |
| Phase 2 | `/api/v1/organizations`, `/api/v1/branches`, `/api/v1/users`, `/api/v1/roles`, `/api/v1/settings` | Multi-org CRUD, branch management, user/role/permission administration, settings |
| Phase 3 | `/api/v1/public/{orgSlug}/**`, `/api/v1/services`, `/api/v1/pricing`, `/api/v1/pages`, `/api/v1/translations`, `/api/v1/compliance` | Multilingual public website, services, transparent pricing history, compliance checklist |
| Phase 4 | `/api/v1/patients`, `/api/v1/doctors`, `/api/v1/staff`, `/api/v1/appointments`, `/api/v1/consultations`, `/api/v1/prescriptions`, `/api/v1/medical-records` | Core clinical operations |
| Phase 5 | `/api/v1/lab/**`, `/api/v1/pharmacy/**`, `/api/v1/invoices`, `/api/v1/payments`, `/api/v1/notifications` | Diagnostics, optional pharmacy, billing & payments |
| Phase 6 | `/api/v1/dashboards/**`, `/api/v1/reports/**`, `/api/v1/documents/**`, `/api/v1/consents/**` | Analytics, CSV/PDF exports, protected document vault, DPDP consent |
