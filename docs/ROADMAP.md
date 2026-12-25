# OpenHCMS Development Roadmap

OpenHCMS is implemented incrementally. Each phase must be implemented, tested, and documented before moving to the next.

## Phase 1: Foundation (Current — Complete in this milestone)
- Repository layout (`backend/`, `frontend/`, `database/migrations/`, `docs/`, `deployment/`).
- Spring Boot 3.5.16 + Java 21 + MySQL 8.x + Flyway (`V1`, `V2`).
- Consistent `ApiResponse<T>` envelope, `PagedResponse<T>`, centralized `@RestControllerAdvice`.
- Security foundation: BCrypt hashing, JWT access tokens, refresh token rotation with family reuse detection, logout/revocation, account lockout, rate limiting, CORS, secure HTTP headers.
- Permission-based RBAC (9 system roles, granular module permissions) and backend `TenantContext` / organization isolation validator.
- Append-only audit logging for authentication and setup events.
- One-time bootstrap setup wizard API + React UI (creates first organization, main branch, and Platform Admin — zero hardcoded secrets).
- React 19 + Vite + React Router + Axios (auto-refresh queue) + Tailwind CSS + i18next (`en`, `mr`, `hi`) with Noto Sans Devanagari fonts.
- Unit, integration, security, and frontend component tests.
- Dockerfiles, Nginx reverse proxy config, and Docker Compose stack.

## Phase 2: Organization Management (Next)
- Full Organization CRUD & onboarding (Platform Admin).
- Branch management (Organization Admin).
- Organization settings UI & API (branding, timezone, currency, hours, deployment options).
- User management, invitations, activation/deactivation.
- Custom role creation and configurable permission assignment (preventing self-privilege escalation).
- Expanded multi-tenant isolation test suite.

## Phase 3: Multilingual Public Website & Pricing Transparency
- Database-driven translation framework (`service_translations`, `page_translations`) with `DRAFT`, `PENDING_REVIEW`, `PUBLISHED` workflow and fallback indicators.
- Public hospital/clinic website pages (Home, About, Doctors, Departments, Services, Treatments, Consultation Charges, Price List, Patient Rights/Responsibilities, Policies, Contact, Emergency, Booking).
- Healthcare pricing transparency module with immutable `pricing_history`, branch/doctor overrides, search/filter, print & PDF export.
- Configurable regulatory compliance checklist (Maharashtra / India) with source, effective date, and review date.
- SEO-friendly URLs and sitemap generation.

## Phase 4: Core Hospital Management
- Patient registration (unique ID, search, allergies, history, strict access controls).
- Doctor & staff management (qualifications, registration, schedules, slots, leaves).
- Appointment booking (public & receptionist, double-booking prevention via DB transaction locking, calendar & list views).
- Consultation notes, diagnosis, prescriptions (printable), follow-ups.

## Phase 5: Business Operations
- Laboratory catalogue, requests, sample tracking, results, downloadable PDF reports.
- Optional modular pharmacy (medicines, batches, expiry/stock alerts, dispensing).
- Billing & payments (invoices, partial payments, refunds, Cash/UPI/Card/Bank transfer, invoice PDF, optional payment gateway interface).
- Notifications (in-app, provider-independent email/SMS interfaces).

## Phase 6: Reporting, Security Hardening & Privacy
- Role-specific dashboards (Organization, Doctor, Receptionist) and financial reports with CSV/PDF export.
- Secure document management vault (local storage abstraction + S3-compatible adapter).
- DPDP Act readiness controls: consent records, retention policies, data masking, export/erasure workflows.
- Expanded security audit, penetration testing checklist, and performance tuning.

## Phase 7: Production Release
- Production hardening for Linux + Docker Compose + Nginx + TLS (Certbot).
- Automated encrypted MySQL backup and restore scripts.
- Prometheus/Grafana-ready observability via Actuator/Micrometer.
- Community release notes, screenshots, and governance docs.
- Future upgrade track: evaluate migration from Spring Boot 3.5.x to Spring Boot 4.x.
