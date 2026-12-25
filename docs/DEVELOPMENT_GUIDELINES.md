# Development Guidelines

1. **Modular Boundaries**: Place domain code under `com.openhcms.<module>` with sub-packages `controller`, `service`, `repository`, `dto`, `entity`, `mapper`, `validation` (only create sub-packages you actually populate).
2. **DTO Discipline**: Never return JPA entities from controllers or accept entities in `@RequestBody`. Always use validated Java `record` DTOs or dedicated DTO classes.
3. **Thin Controllers**: Controllers handle HTTP routing, `@Valid` validation, `@PreAuthorize`, and wrapping results in `ApiResponse.ok(...)`. Put business logic and `@Transactional` boundaries in services.
4. **Tenant Safety**: Every tenant-owned query must scope by `organizationId`. Validate caller access via `TenantAccessValidator` — never trust an `organizationId` sent by the client.
5. **Authorization**: Guard endpoints with granular permission authorities (`hasAuthority('module:action')`), not role-name checks.
6. **Exception Handling**: Throw meaningful domain exceptions (`ResourceNotFoundException`, `ConflictException`, `TenantAccessDeniedException`, etc.) handled by `GlobalExceptionHandler`. Never leak stack traces or internal SQL details to API callers.
7. **Database Migrations**: Keep canonical Flyway SQL migrations in `database/migrations/` named `V<N>__<description>.sql`. Keep migrations ANSI/MySQL 8.x clean so both MySQL 8 and H2 MySQL-mode tests pass. Never commit passwords or real patient data.
8. **Localization**: All visible frontend UI strings must go through `i18next` (`t('...')`) with keys maintained in `en`, `mr`, and `hi`. Use `Intl.DateTimeFormat` and `Intl.NumberFormat` helpers for localized dates/numbers.
9. **Auditability**: Record security-sensitive, permission, pricing, billing, and clinical access/modification actions via `AuditLogService`.
10. **Testing**: Every new backend feature requires unit/integration tests covering happy path, validation failure, unauthorized access, and cross-tenant isolation. Frontend forms/pages require React Testing Library tests.
