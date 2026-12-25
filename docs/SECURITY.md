# Security Policy & Design

## Reporting a Vulnerability
Do **not** open public GitHub issues for security vulnerabilities. Report suspected vulnerabilities privately to the repository maintainers with reproduction steps and impact assessment.

## Security Controls (Phase 1 Baseline)
- **Authentication**: Stateless JWT access tokens (`HS256`, configurable TTL, default 15 minutes) paired with rotating opaque refresh tokens (SHA-256 hashed at rest, default 7 days). Replaying a revoked refresh token invalidates the entire token family.
- **Password Storage**: BCrypt hashing (cost factor 12 in runtime profiles). Plain-text passwords are never logged, stored, or returned.
- **Account Lockout**: Repeated failed login attempts lock the account temporarily (default: 5 failures → 15-minute lock).
- **Authorization**: Permission-based RBAC enforced on backend endpoints (`@PreAuthorize("hasAuthority('...')")`), never solely on the frontend or hardcoded role names.
- **Organization Isolation**: `TenantContext` is derived strictly from the authenticated user's verified token and database record. Cross-organization access attempts are rejected with HTTP `403` and recorded in `audit_logs`.
- **Rate Limiting**: Built-in sliding-window rate limiter protecting `/api/v1/auth/**` and `/api/v1/setup/**` against brute-force attacks.
- **HTTP Security Headers**: `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: strict-origin-when-cross-origin`, `Content-Security-Policy` headers configured on both Spring Security and Nginx.
- **Input Validation**: Jakarta Bean Validation (`@Valid`) on all incoming request DTOs; parameterized JPA queries prevent SQL injection.
- **Audit Trail**: Append-only `audit_logs` capturing logins, failed logins, lockouts, password changes, logouts, setup initialization, and permission denials with correlation IDs and IP addresses.
- **Bootstrap Protection**: No default admin credentials exist in source code or migrations. One-time `/api/v1/setup/initialize` supports an optional `OPENHCMS_SETUP_TOKEN` and locks permanently after initialization.

## Privacy & Regulatory Note (India / DPDP Act)
OpenHCMS is designed to support privacy-by-design practices aligned with the Digital Personal Data Protection Act (India), including data minimization, strict role-scoped access, audit trails, and planned consent management (`consent_records` in Phase 6). **Deploying OpenHCMS does not by itself confer legal or regulatory certification**; each healthcare establishment must configure policies, notices, retention rules, and operational controls according to applicable law.
