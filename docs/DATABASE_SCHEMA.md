# OpenHCMS Database Schema & ER Diagram

OpenHCMS uses **MySQL 8.x** with `utf8mb4` character encoding (`utf8mb4_unicode_ci`) to store Marathi (Devanagari), Hindi (Devanagari), English, and future Indian/international scripts reliably.

All schema changes are versioned with **Flyway**. Canonical SQL migration scripts live in `database/migrations/` and are bundled into the backend classpath at build time.

---

## 1. Entity-Relationship (ER) Diagram

```mermaid
erDiagram
    %% Phase 1: Foundation, Multi-Tenancy, RBAC, Auth & Audit
    languages ||--o{ organizations : "default_language"
    organizations ||--o{ branches : "has"
    organizations ||--o{ organization_settings : "configures"
    organizations ||--o{ users : "employs_or_registers"
    organizations ||--o{ roles : "customizes"
    organizations ||--o{ audit_logs : "records"
    branches ||--o{ users : "default_branch"
    users ||--o{ user_roles : "assigned"
    roles ||--o{ user_roles : "granted_to"
    roles ||--o{ role_permissions : "includes"
    permissions ||--o{ role_permissions : "mapped_in"
    users ||--o{ refresh_tokens : "holds"
    users ||--o{ audit_logs : "performs"

    %% Phase 3: Multilingual Content, Services & Transparent Pricing
    organizations ||--o{ services : "offers"
    services ||--o{ service_translations : "localized_as"
    languages ||--o{ service_translations : "in_language"
    services ||--o{ pricing : "priced_by"
    branches ||--o{ pricing : "branch_override"
    doctors ||--o{ pricing : "doctor_fee"
    pricing ||--o{ pricing_history : "snapshots"
    organizations ||--o{ website_pages : "publishes"
    website_pages ||--o{ page_translations : "localized_as"
    languages ||--o{ page_translations : "in_language"
    organizations ||--o{ compliance_requirements : "tracks"

    %% Phase 4: Core Hospital Operations
    organizations ||--o{ patients : "registers"
    users |o--o| patients : "portal_account"
    organizations ||--o{ doctors : "engages"
    users |o--o| doctors : "doctor_account"
    organizations ||--o{ staff : "employs"
    users |o--o| staff : "staff_account"
    patients ||--o{ appointments : "books"
    doctors ||--o{ appointments : "sees"
    branches ||--o{ appointments : "hosted_at"
    appointments ||--o| consultations : "results_in"
    consultations ||--o{ prescriptions : "issues"
    prescriptions ||--o{ prescription_items : "contains"
    patients ||--o{ medical_records : "owns"
    consultations |o--o{ medical_records : "documents"

    %% Phase 5: Laboratory, Pharmacy, Billing, Payments, Notifications
    organizations ||--o{ laboratory_tests : "catalogues"
    patients ||--o{ laboratory_requests : "tested_via"
    consultations |o--o{ laboratory_requests : "orders"
    laboratory_tests ||--o{ laboratory_requests : "requested_test"
    laboratory_requests ||--o{ laboratory_results : "produces"
    organizations ||--o{ medicines : "stocks"
    medicines ||--o{ medicine_batches : "batched_in"
    medicine_batches ||--o{ pharmacy_transactions : "dispensed_via"
    prescriptions |o--o{ pharmacy_transactions : "fulfilled_by"
    patients ||--o{ invoices : "billed_on"
    branches ||--o{ invoices : "issued_by"
    invoices ||--o{ invoice_items : "line_items"
    invoices ||--o{ payments : "settled_by"
    organizations ||--o{ notifications : "sends"
    users |o--o{ notifications : "receives"

    %% Phase 6: Documents & Consent (DPDP)
    organizations ||--o{ documents : "stores"
    patients ||--o{ consent_records : "grants"
    organizations ||--o{ consent_records : "collects"
```

---

## 2. Table Inventory by Phase

### Phase 1 — Implemented Migrations (`V1`, `V2`)

| Table | Purpose | Key Constraints & Indexes |
| --- | --- | --- |
| `languages` | Extensible locale registry (`en`, `mr`, `hi`, ...) | PK `code` (ISO 639-1), `is_rtl`, `is_active` |
| `organizations` | Healthcare establishments (hospital, clinic, nursing home, diagnostic, dental, physio, multi-speciality, other) | Unique `slug`, unique `registration_number` (nullable), FK `default_language_code`, `status`, soft delete `deleted_at` |
| `branches` | Physical locations under an organization | FK `organization_id`, unique `(organization_id, code)`, `is_main_branch`, soft delete |
| `organization_settings` | Key-value configuration per organization (branding, timezone, currency, date format, hours, flags) | FK `organization_id`, unique `(organization_id, setting_key)` |
| `users` | Authenticated identities across all roles | Unique `email`, nullable FK `organization_id` (NULL only for platform admins), FK `default_branch_id`, `password_hash` (BCrypt), `failed_login_attempts`, `locked_until`, `token_version`, soft delete |
| `roles` | System default roles (`organization_id IS NULL`) and org-custom roles | Unique `(role_scope_key, code)` via unique constraint, `is_system` |
| `permissions` | Fine-grained RBAC capability keys (`module:action`) | Unique `code`, indexed `module_name` |
| `user_roles` | Many-to-many user-to-role assignment | Composite PK `(user_id, role_id)` |
| `role_permissions` | Many-to-many role-to-permission assignment | Composite PK `(role_id, permission_id)` |
| `refresh_tokens` | Hashed JWT refresh tokens for rotation & revocation | Unique `token_hash`, indexed `family_id`, `user_id`, `expires_at`, `revoked_at` |
| `audit_logs` | Append-only audit trail for auth, RBAC, clinical, and billing events | Indexed `(organization_id, created_at)`, `(user_id, created_at)`, `(entity_type, entity_id)`, `(action)` |

### Phase 3 — Planned Migrations (Multilingual Website & Pricing)

| Table | Key Relationships & Notes |
| --- | --- |
| `services` | FK `organization_id`; category, code, base status, publish state |
| `service_translations` | FK `service_id`, FK `language_code`, unique `(service_id, language_code)`, translation `status` (`DRAFT`, `PENDING_REVIEW`, `PUBLISHED`) |
| `pricing` | FK `organization_id`, `service_id`, nullable `branch_id`, nullable `doctor_id`; amount, currency (`INR`), effective/expiry dates, publish flag |
| `pricing_history` | Immutable snapshot on every price change (`pricing_id`, old/new amount, reason, changed_by, changed_at) |
| `website_pages` | FK `organization_id`; slug, page_type, published flag, display order |
| `page_translations` | FK `page_id`, FK `language_code`, unique `(page_id, language_code)`, title, body, translation `status` |
| `compliance_requirements` | FK `organization_id`; requirement classification (`MANDATORY_REGULATORY`, `ORGANIZATION_SPECIFIC`, `OPTIONAL_PLATFORM`), source, effective_date, review_date, status |

### Phase 4 — Planned Migrations (Core Hospital Operations)

| Table | Key Relationships & Notes |
| --- | --- |
| `patients` | FK `organization_id`, nullable FK `user_id`; unique `(organization_id, patient_uid)`, demographics, emergency contact, allergies, conditions, soft delete |
| `doctors` | FK `organization_id`, nullable FK `user_id`; qualification, specialization, council registration no., experience, fee, working hours, branch mapping |
| `staff` | FK `organization_id`, nullable FK `user_id`; employee code, department, designation, joining date |
| `appointments` | FK `organization_id`, `branch_id`, `patient_id`, `doctor_id`; scheduled start/end, type, status, unique slot/pessimistic lock to prevent double booking |
| `consultations` | FK `organization_id`, `appointment_id`, `patient_id`, `doctor_id`; symptoms, notes, diagnosis, observations, follow-up date |
| `prescriptions` | FK `organization_id`, `consultation_id`, `patient_id`, `doctor_id`; unique rx number, notes, status |
| `prescription_items` | FK `prescription_id`; medicine name, dosage, frequency, duration, instructions |
| `medical_records` | FK `organization_id`, `patient_id`, nullable `consultation_id`; record type, clinical summary, strict access control |

### Phase 5 — Planned Migrations (Laboratory, Pharmacy, Billing, Notifications)

| Table | Key Relationships & Notes |
| --- | --- |
| `laboratory_tests` | FK `organization_id`; test code, name, category, default price, unit/reference range |
| `laboratory_requests` | FK `organization_id`, `patient_id`, nullable `consultation_id`, `test_id`; sample info, status lifecycle |
| `laboratory_results` | FK `request_id`; result values, remarks, verified_by, report document FK |
| `medicines` | FK `organization_id`; generic/brand name, category, unit, reorder threshold (optional module) |
| `medicine_batches` | FK `medicine_id`; batch_no, expiry_date, purchase_price, selling_price, quantity_available |
| `pharmacy_transactions` | FK `organization_id`, `batch_id`, nullable `prescription_id`, nullable `patient_id`; transaction type, qty, amount |
| `invoices` | FK `organization_id`, `branch_id`, `patient_id`; unique `(organization_id, invoice_no)`, totals, balance, status |
| `invoice_items` | FK `invoice_id`; item type (`CONSULTATION`, `SERVICE`, `LAB`, `PHARMACY`, `OTHER`), ref_id, qty, unit_price, line_total |
| `payments` | FK `organization_id`, `invoice_id`; amount, method (`CASH`, `UPI`, `CARD`, `BANK_TRANSFER`, `OTHER`), reference, refund flag |
| `notifications` | FK `organization_id`, nullable `user_id`; channel (`IN_APP`, `EMAIL`, `SMS`), type, title, body, read_at, delivery status |

### Phase 6 — Planned Migrations (Documents & Privacy Consent)

| Table | Key Relationships & Notes |
| --- | --- |
| `documents` | FK `organization_id`; owner_type, owner_id, storage_provider (`LOCAL`/`S3`), storage_key, mime_type, size, sha256, never publicly served |
| `consent_records` | FK `organization_id`, `patient_id`; purpose, notice_version, language_code, granted_at, withdrawn_at (DPDP Act readiness) |

---

## 3. Data Integrity & Audit Rules

- **Soft deletes**: `organizations`, `branches`, and `users` (and later `patients`, `doctors`, `staff`) use `deleted_at` to preserve clinical/financial history.
- **Immutable records**: `audit_logs` and `pricing_history` are append-only; no UPDATE/DELETE endpoints are exposed.
- **No silent overwrites**: financial invoices, payments, prescriptions, and historical prices retain full provenance.
- **Timestamps**: all timestamps are stored in UTC (`TIMESTAMP`) and formatted according to the organization's configured timezone (default `Asia/Kolkata`).
