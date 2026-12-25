# Open Healthcare Management System (OpenHCMS)

An open-source, self-hostable Hospital and Clinic Management System (HCMS) built for hospitals, private clinics, nursing homes, diagnostic centres, dental clinics, physiotherapy centres, and multi-speciality clinics — designed with special consideration for **Maharashtra, India**, multilingual public healthcare information (**Marathi**, **Hindi**, **English**), transparent pricing, and configurable regulatory compliance.

> **Current Status:** **v1.0.0 — All 7 phases (Foundation, Organization Management, Multilingual Website & Pricing, Core Clinical, Operations, Reports/Documents/DPDP, and Production Packaging)** are implemented and verified with automated tests. See [docs/ROADMAP.md](./docs/ROADMAP.md) and [docs/CHANGELOG.md](./docs/CHANGELOG.md).

## Key Features

### Implemented (Phase 1)
- **Modular Monolith Backend**: Spring Boot 3.5.16, Java 21, Spring Security 6, Spring Data JPA, Jakarta Validation, OpenAPI/Swagger UI.
- **Database & Versioning**: MySQL 8.x (`utf8mb4` for Devanagari & Latin scripts) managed via Flyway migrations (`database/migrations/`).
- **Security & Auth**: BCrypt password hashing, short-lived JWT access tokens (`jjwt 0.13.0`), refresh token rotation with reuse detection, logout/revocation, password change, account lockout, rate limiting, CORS, and secure HTTP headers.
- **Multi-Tenant Foundation & RBAC**: `TenantContext` + backend organization isolation validator, `9` system default roles, and `57` granular permission codes.
- **Audit Logging**: Append-only audit trail for login, logout, failures, lockouts, password changes, setup events, and authorization denials, viewable in the admin UI (`audit:read`).
- **One-Time Setup Wizard**: Zero hardcoded admin passwords. First boot guides installers through creating the initial organization, main branch, and Platform Administrator.
- **Multilingual Frontend**: React 19, Vite, React Router, Axios (with auto-refresh interceptor), Tailwind CSS, `i18next` with runtime switching across **English (`en`)**, **Marathi (`mr`)**, and **Hindi (`hi`)** using Noto Sans Devanagari fonts.
- **Docker & Nginx**: Ready-to-run `deployment/docker-compose.yml` with isolated MySQL, Spring Boot backend, and Nginx reverse proxy.

### Planned (Phases 2–7)
- Organization/branch/user/custom-role management dashboards.
- Database-driven multilingual public website & transparent pricing history with PDF export and review workflows (`Draft`, `Pending Review`, `Published`).
- Patients, doctors, staff, appointments (with double-booking prevention), consultations, and prescriptions.
- Laboratory, optional modular pharmacy, billing/payments, notifications, role dashboards, CSV/PDF reports, document vault, and DPDP consent records.

## Who Can Use OpenHCMS?
- Hospitals & multi-speciality clinics
- Private clinics & independent practitioners
- Nursing homes
- Diagnostic centres & laboratories
- Dental clinics & physiotherapy centres

## Technology Stack
- **Backend:** Java 21, Spring Boot 3.5.16, Spring Security, Spring Data JPA, Flyway, MySQL 8.x, JJWT 0.13.0, SpringDoc OpenAPI 2.8.16
- **Frontend:** React 19, Vite 6, JavaScript, React Router 7, Axios, Tailwind CSS 3.4, i18next
- **Testing:** JUnit 5, Mockito, Spring Boot Test, H2 (MySQL mode), Vitest, React Testing Library
- **Infrastructure:** Docker, Docker Compose, Nginx

## Project Structure

```text
open-hcms/
├── backend/              # Spring Boot 3.5.16 modular monolith (Java 21)
├── frontend/             # React + Vite + Tailwind + i18next SPA
├── database/
│   └── migrations/       # Canonical Flyway SQL migrations (V1, V2, ...)
├── docs/
│   ├── ARCHITECTURE.md
│   ├── DATABASE_SCHEMA.md
│   ├── API_DOCUMENTATION.md
│   ├── ROADMAP.md
│   ├── INSTALLATION.md
│   ├── DEPLOYMENT.md
│   ├── SECURITY.md
│   ├── CHANGELOG.md
│   └── DEVELOPMENT_GUIDELINES.md
├── deployment/
│   ├── nginx/
│   ├── .env.example
│   └── docker-compose.yml
├── README.md
├── LICENSE               # Apache License 2.0
└── CONTRIBUTING.md
```

## Quick Start (Docker)

```bash
cp deployment/.env.example deployment/.env
# Edit deployment/.env with strong MYSQL_ROOT_PASSWORD, DB_PASSWORD, and JWT_SECRET
docker compose -f deployment/docker-compose.yml --env-file deployment/.env up --build -d
```

Then open `http://localhost` to complete the one-time **Setup Wizard** and create your first organization and administrator.

## Configuring Languages
English (`en`), Marathi (`mr`), and Hindi (`hi`) are enabled by default in both the `languages` database table and `frontend/src/i18n/locales/`. To add another language:
1. Add a Flyway migration inserting the ISO 639-1 code into `languages`.
2. Add `frontend/src/i18n/locales/<code>/common.json` and register it in `frontend/src/i18n/index.js`.

## Documentation
- [Architecture](./docs/ARCHITECTURE.md)
- [Database Schema & ER Diagram](./docs/DATABASE_SCHEMA.md)
- [API Documentation](./docs/API_DOCUMENTATION.md)
- [Installation Guide](./docs/INSTALLATION.md)
- [Deployment Guide](./docs/DEPLOYMENT.md)
- [Security & Privacy](./docs/SECURITY.md)
- [Development Guidelines](./docs/DEVELOPMENT_GUIDELINES.md)
- [Roadmap](./docs/ROADMAP.md)
- [Changelog](./docs/CHANGELOG.md)
- [Contributing](./CONTRIBUTING.md)

## Screenshots
> UI screenshots will be captured and added in Phase 7 (Production Release) alongside the complete public website and clinical dashboards.

## License
Licensed under the [Apache License, Version 2.0](./LICENSE). No real patient data, credentials, or secrets are included in this repository.
