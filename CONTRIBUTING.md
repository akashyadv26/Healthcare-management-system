# Contributing to OpenHCMS

Thank you for contributing to OpenHCMS — an open-source Hospital and Clinic Management System built for independent healthcare providers, with special care for multilingual public information in Maharashtra, India.

## Code of Conduct
Be respectful, constructive, and patient-safety minded. Never commit real patient data, personal credentials, API keys, or production secrets.

## How to Contribute
1. Fork the repository and create a feature branch from `main` (e.g., `feat/branch-management`, `fix/jwt-refresh-race`).
2. Follow the architectural rules in [docs/DEVELOPMENT_GUIDELINES.md](./docs/DEVELOPMENT_GUIDELINES.md) and [docs/ARCHITECTURE.md](./docs/ARCHITECTURE.md).
3. Add database changes exclusively as new numbered Flyway migrations in `database/migrations/` (never modify an already-released migration).
4. Keep backend authorization enforced via granular permissions (`hasAuthority(...)`) and validate `organization_id` on every tenant-scoped operation.
5. Write unit and integration tests for backend logic (`mvn test`) and component/form tests for frontend changes (`npm test`).
6. Keep localization keys synchronized across `en`, `mr`, and `hi` in `frontend/src/i18n/locales/`. Never rely solely on unreviewed machine translation for medical or legal text.
7. Update documentation (`docs/API_DOCUMENTATION.md`, `docs/DATABASE_SCHEMA.md`, `docs/CHANGELOG.md`) when APIs or schema change.
8. Open a Pull Request describing the motivation, changes, test evidence, and security/privacy impact.

## License
By contributing, you agree that your contributions will be licensed under the [Apache License 2.0](./LICENSE).
