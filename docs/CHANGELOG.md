# Changelog

All notable changes to OpenHCMS are documented in this file. Format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [1.0.0] - 2026-12-25 (Phases 1–7 Complete)

### Phase 1: Foundation
- Modular monolith Spring Boot `3.5.16` / Java `21` backend, React `19` / Vite `6` / Tailwind `3.4` / `i18next` (`en`, `mr`, `hi`) frontend, MySQL `8.x` + Flyway (`V1`, `V2`).
- `ApiResponse<T>` / `PagedResponse<T>`, `GlobalExceptionHandler`, correlation IDs, JWT access tokens (`jjwt 0.13.0`), refresh token rotation with reuse detection, BCrypt hashing, account lockout, rate limiting, `9` system roles, `57` granular permissions, `TenantContext`, append-only `audit_logs`, and one-time Setup Wizard.

### Phase 2: Organization Management
- Full CRUD APIs and UI for organizations, branches, organization settings, users, and custom org roles with strict anti-privilege-escalation and immediate token revocation on deactivation.

### Phase 3: Multilingual Public Website & Pricing Transparency
- Flyway `V3`: `services`, `service_translations`, `pricing`, immutable `pricing_history`, `website_pages`, `page_translations`, `compliance_requirements`.
- `DRAFT` / `PENDING_REVIEW` / `PUBLISHED` translation workflow with fallback indicators.
- Public website (`/org/:slug`), searchable printable price list, and `/api/v1/public/{orgSlug}/sitemap.xml`.

### Phase 4: Core Hospital Management
- Flyway `V4`: `patients`, `doctors`, `staff`, `appointments`, `consultations`, `prescriptions`, `prescription_items`, `medical_records`.
- Pessimistic write lock on doctor rows during booking to prevent concurrent double-booking.
- Clinical React pages (`PatientsPage`, `DoctorsPage`, `AppointmentsPage`).

### Phase 5: Laboratory, Optional Pharmacy, Billing & Notifications
- Flyway `V5`: `laboratory_tests`, `laboratory_requests`, `laboratory_results`, `medicines`, `medicine_batches`, `pharmacy_transactions`, `invoices`, `invoice_items`, `payments`, `notifications`.
- Optional modular pharmacy gated by `module.pharmacy.enabled`.
- Partial payments, overpayment protection, refunds, provider-independent `PaymentGatewayProvider` & `NotificationChannelProvider` interfaces, and `OperationsPage`.

### Phase 6: Dashboards, Reports, Documents & DPDP Consent
- Flyway `V6`: `documents` and `consent_records`.
- Real aggregated dashboard API, formula-safe CSV financial export (`report:export`).
- Access-controlled local document vault (`DocumentStorageProvider` S3-ready abstraction) with extension allowlist, size limit, SHA-256 checksum, and path-traversal protection.
- DPDP Act readiness consent grant & withdrawal endpoints.

### Phase 7: Production Release
- Production backup/restore scripts (`deployment/scripts/backup.sh`, `restore.sh`) with SHA-256 verification.
- Updated documentation, Docker Compose validation, full backend/frontend test pass, and packaged executable JAR.
