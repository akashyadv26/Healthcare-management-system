# Open Healthcare Management System (OpenHCMS) — Architecture

## 1. Architectural Style: Modular Monolith

OpenHCMS is designed as a **modular monolith** to stay simple to self-host, easy to audit, transactionally consistent, and operationally lightweight for small clinics as well as multi-branch hospitals.

Key principles:
- **Strict module boundaries** under `com.openhcms.<module>` with clearly separated `controller`, `service`, `repository`, `dto`, `entity`, `mapper`, and `validation` sub-packages.
- **No direct JPA entity exposure** on REST endpoints; every request and response uses explicit DTOs.
- **Thin controllers, transactional services**: business rules, tenant isolation checks, and audit events live in services.
- **Service extraction readiness**: modules communicate via service interfaces and domain IDs rather than leaking repository internals across modules.
- **No mandatory paid/proprietary SaaS dependencies**: storage, notifications, and payment gateways are defined behind provider-independent interfaces.

## 2. Technology Stack & Selected Versions

| Layer | Technology | Version | Purpose |
| --- | --- | --- | --- |
| Runtime | Java (OpenJDK LTS) | 21 | Backend runtime |
| Framework | Spring Boot | 3.5.16 | Modular REST API, DI, auto-config |
| Security | Spring Security | 6.5.x (managed) | Stateless JWT auth, RBAC & permission guards |
| Persistence | Spring Data JPA / Hibernate | 6.6.x (managed) | Relational ORM |
| Validation | Jakarta Validation / Hibernate Validator | managed | Request DTO validation |
| Auth Tokens | JJWT (`jjwt-api`, `jjwt-impl`, `jjwt-jackson`) | 0.13.0 | Signed HS256 JWT access tokens |
| API Docs | SpringDoc OpenAPI Starter WebMVC UI | 2.8.16 | OpenAPI 3 & Swagger UI |
| Database | MySQL | 8.x | Primary relational database (`utf8mb4`) |
| Migrations | Flyway | managed | Versioned schema migrations (`database/migrations`) |
| Test DB | H2 (MySQL mode) | managed (test) | Fast isolated integration tests |
| Frontend | React + Vite | 19.x / 6.x | SPA frontend (JavaScript) |
| Routing | React Router | 7.x | Public & authenticated routing |
| HTTP Client | Axios | 1.x | API client with token refresh interceptor |
| Styling | Tailwind CSS | 3.4.x | Responsive utility-first UI |
| Localization | i18next + react-i18next | 24.x / 15.x | Runtime `en`, `mr`, `hi` localization |
| Icons | lucide-react | 0.4x | Clean UI iconography |
| Frontend Tests | Vitest + React Testing Library | 3.x / 16.x | Component & auth flow tests |
| Infrastructure | Docker, Docker Compose, Nginx | 24+ / alpine | Containerized Linux deployment |

> **Upgrade Note:** Spring Boot `3.5.16` is the final OSS release of the 3.x line targeted in the project requirements. A future upgrade path to Spring Boot 4.x / Hibernate 7.x is tracked in [ROADMAP.md](./ROADMAP.md).

## 3. High-Level System Architecture

```mermaid
flowchart TB
    Browser["Browser (Desktop / Tablet / Mobile)\nReact + Vite + i18next (en / mr / hi)"]
    Nginx["Nginx Reverse Proxy\nTLS, Security Headers, Static Assets, /api Proxy"]
    subgraph Backend["OpenHCMS Backend (Spring Boot 3.5.16 / Java 21)"]
        Filters["Security & Cross-Cutting Filters\nRateLimit -> CorrelationId -> JwtAuth -> TenantContext"]
        API["REST Controllers (/api/v1/**)\nDTO Validation & ApiResponse Envelope"]
        Services["Domain Services\nRBAC Guards, Business Rules, @Transactional"]
        Repos["Spring Data JPA Repositories\nOrganization-Scoped Queries"]
        Audit["Audit Logging Service\nAppend-Only Security & Clinical Trail"]
    end
    DB[("MySQL 8.x (utf8mb4)\nFlyway Migrations")]
    Storage["File Storage Abstraction\nLocal FS (Phase 1+) / S3-Compatible (Future)"]

    Browser -->|HTTPS| Nginx
    Nginx -->|SPA static files| Browser
    Nginx -->|/api/v1/**| Filters
    Filters --> API
    API --> Services
    Services --> Repos
    Services --> Audit
    Repos --> DB
    Audit --> DB
    Services --> Storage
```

## 4. Multi-Organization & Multi-Tenancy Strategy

OpenHCMS uses a **shared-database, shared-schema, tenant-discriminator (`organization_id`)** architecture with backend enforcement:

1. Every organization-owned record contains `organization_id` (and `branch_id` where branch-scoped).
2. On every authenticated request, `JwtAuthenticationFilter` populates `TenantContext` from the verified JWT claims and current user record — **never trusting an `organization_id` from request headers/body without validating membership**.
3. `TenantAccessValidator` enforces:
   - Platform Administrators (`platform:manage`) may manage organizations system-wide and explicitly target an organization context when performing platform operations.
   - All other users are strictly confined to their own `organization_id`. Attempting to read or modify another organization's resource throws `TenantAccessDeniedException` (HTTP `403`).
4. Deployment modes controlled via `OPENHCMS_DEPLOYMENT_MODE`:
   - `SINGLE_ORG`: self-hosted mode for a single hospital, clinic, or nursing home.
   - `MULTI_ORG`: SaaS/regional mode hosting multiple independent healthcare organizations.

## 5. Authentication & Authorization Flow

```mermaid
sequenceDiagram
    participant Client as React Frontend
    participant API as AuthController
    participant Auth as AuthService
    participant DB as MySQL

    Client->>API: POST /api/v1/auth/login (email, password, orgSlug?)
    API->>Auth: authenticate()
    Auth->>DB: Load user + roles + permissions
    Auth->>Auth: Verify BCrypt password, account status, lock status
    Auth->>DB: Persist hashed RefreshToken (SHA-256)
    Auth->>DB: Append AUDIT log (LOGIN_SUCCESS / LOGIN_FAILURE)
    Auth-->>Client: accessToken (JWT 15m) + refreshToken (7d) + user profile

    Client->>API: GET /api/v1/auth/me (Authorization: Bearer <accessToken>)
    API->>API: Validate JWT signature, expiry, token version & load TenantContext
    API-->>Client: ApiResponse<UserProfileResponse>

    Client->>API: POST /api/v1/auth/refresh (refreshToken)
    API->>Auth: rotateRefreshToken()
    Auth->>DB: Verify hash, not revoked, not expired (reuse revokes family!)
    Auth->>DB: Revoke old token, issue new token pair
    Auth-->>Client: New accessToken + refreshToken
```

Key security properties:
- **Short-lived JWT access tokens** signed with HMAC-SHA256 (`HS256`) using a strong secret supplied via environment variable (`JWT_SECRET`, minimum 32 bytes / 256 bits).
- **Refresh token rotation with family reuse detection**: raw refresh tokens are never stored in MySQL; only their SHA-256 hash is persisted. Replaying a rotated token revokes the entire token family.
- **Permission-based authorization**: controllers and services check granular permission authorities (`hasAuthority('org:manage')`), not hardcoded role names.
- **Account lockout protection**: configurable failed login threshold temporarily locks the account and records failed login audit logs.

## 6. Backend Package Structure

All backend source files live under `backend/src/main/java/com/openhcms/`:

```text
com.openhcms
├── OpenHcmsApplication.java
├── config/                 # OpenAPI, Web/CORS, JPA Auditing, Security properties, Async
├── security/               # JwtService, JwtAuthFilter, TenantContext, RateLimitFilter, CustomUserDetails
├── common/                 # ApiResponse, PagedResponse, BaseEntity, TenantScopedEntity, CorrelationIdFilter
├── exception/              # GlobalExceptionHandler, ErrorCode, domain exceptions
├── auth/                   # Login, register, refresh rotation, logout, bootstrap setup
├── organization/           # Organization entity, types, repository, service (expanded in Phase 2)
├── branch/                 # Branch entity & repository (expanded in Phase 2)
├── user/                   # User entity, repository, profile APIs (expanded in Phase 2)
├── role/                   # Role entity & repository (expanded in Phase 2)
├── permission/             # Permission entity & repository (expanded in Phase 2)
├── settings/               # OrganizationSetting entity & repository (expanded in Phase 2)
├── localization/           # Language entity, registry (expanded in Phase 3 with translations)
├── audit/                  # Append-only AuditLog entity, service, repository
│
│   # Planned domain modules (Phases 3–6)
├── content/                # Public website pages, page translations, announcements
├── services/               # Healthcare service catalogue & translations
├── pricing/                # Pricing, pricing history, public price list, compliance config
├── patient/                # Patient registration, history, allergies, search
├── doctor/                 # Doctor profiles, schedules, slots, leaves
├── staff/                  # Staff profiles, department assignments
├── appointment/            # Booking, double-booking lock, check-in, calendar
├── consultation/           # Clinical notes, symptoms, diagnosis, follow-ups
├── prescription/           # Prescriptions, items, printable layout
├── medicalrecord/          # Protected medical records & longitudinal view
├── laboratory/             # Test catalogue, requests, samples, results, PDF reports
├── pharmacy/               # Optional module: medicines, batches, dispensing, stock alerts
├── billing/                # Invoices, invoice items, discounts, PDF export
├── payment/                # Payments, partial payments, refunds, gateway interface
├── notification/           # In-app, optional email/SMS provider interfaces
├── reports/                # Role dashboards, CSV/PDF exports
└── document/               # Access-controlled local/S3-ready document management
```

## 7. Frontend Folder Structure

```text
frontend/
├── public/
├── src/
│   ├── api/                # Axios instance, interceptors (JWT + refresh queue), API modules
│   ├── components/
│   │   ├── layout/         # AppShell, Sidebar, Topbar, PublicHeader, PublicFooter
│   │   ├── ui/             # Button, Input, Card, Alert, Badge, Spinner, EmptyState, Toast
│   │   └── common/         # LanguageSwitcher, ProtectedRoute, PermissionGate
│   ├── context/            # AuthContext (session, login, logout, permission checks)
│   ├── i18n/
│   │   ├── index.js        # i18next initialization, persistence, fallback config
│   │   └── locales/
│   │       ├── en/common.json
│   │       ├── mr/common.json
│   │       └── hi/common.json
│   ├── pages/
│   │   ├── auth/           # LoginPage, SetupWizardPage
│   │   ├── dashboard/      # DashboardPage (role/permission-aware Phase 1 overview)
│   │   ├── public/         # PublicHomePage (multilingual landing shell)
│   │   ├── admin/          # AuditLogsPage (Phase 1), placeholders routed only when built
│   │   └── errors/         # NotFoundPage, UnauthorizedPage
│   ├── utils/              # Date/number locale formatters, token storage helpers
│   ├── test/               # Vitest setup & tests
│   ├── App.jsx
│   ├── main.jsx
│   └── index.css           # Tailwind directives + Devanagari typography stack
├── Dockerfile
├── index.html
├── package.json
├── tailwind.config.js
└── vite.config.js
```

## 8. Module Dependencies

```mermaid
flowchart LR
    common["common / exception"]
    audit["audit"]
    security["security"]
    org["organization / branch / settings"]
    rbac["user / role / permission"]
    loc["localization"]
    auth["auth"]
    content["content / services / pricing (P3)"]
    clinical["patient / doctor / staff / appointment (P4)"]
    care["consultation / prescription / medicalrecord (P4)"]
    ops["laboratory / pharmacy / billing / payment (P5)"]
    rep["reports / notification / document (P5-P6)"]

    security --> common
    security --> rbac
    audit --> common
    org --> common
    rbac --> org
    auth --> security
    auth --> rbac
    auth --> org
    auth --> loc
    auth --> audit
    content --> org
    content --> loc
    clinical --> org
    clinical --> rbac
    care --> clinical
    ops --> care
    ops --> content
    rep --> ops
    rep --> audit
```

## 9. Maharashtra & India Regulatory Design Principles

- **Multilingual-first**: Marathi (`mr`), Hindi (`hi`), and English (`en`) supported from Phase 1 on the frontend with Noto Sans Devanagari font support and extensible `languages` registry on the backend.
- **No silent machine translation**: medical instructions, legal text, and public policies support `DRAFT` → `PENDING_REVIEW` → `PUBLISHED` workflows (Phase 3).
- **Configurable compliance**: regulatory checklist items carry source citation, effective date, review date, and category (`MANDATORY_REGULATORY`, `ORGANIZATION_SPECIFIC`, `OPTIONAL_PLATFORM`) rather than hardcoded assumptions.
- **Privacy by design (DPDP Act readiness)**: minimum necessary data collection, strict backend authorization, consent records (`consent_records`), immutable audit trail, sensitive data masking, and no claims of automatic legal certification.
