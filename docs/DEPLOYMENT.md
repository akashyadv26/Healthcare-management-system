# OpenHCMS Deployment Guide (Linux / Docker / Nginx)

## Architecture
The production compose stack runs three isolated containers on an internal bridge network:
1. `db` — MySQL 8.4 (`utf8mb4_unicode_ci`), persisted on a named volume, **not exposed to the host internet**.
2. `backend` — Spring Boot 3.5.16 running as a non-root user on port `8080` (internal only).
3. `frontend` — Nginx serving the built Vite SPA and reverse-proxying `/api/` and `/actuator/health` to `backend`.

## Deployment Checklist
- Set `SPRING_PROFILES_ACTIVE=prod` (disables verbose errors; enforces strict `JWT_SECRET` length).
- Use strong, unique passwords for `MYSQL_ROOT_PASSWORD` and `DB_PASSWORD`.
- Generate `JWT_SECRET` with `openssl rand -base64 48`.
- Set `OPENHCMS_SETUP_TOKEN` before first boot on internet-facing servers so only an authorized installer can complete `/setup`.
- Set `OPENHCMS_CORS_ALLOWED_ORIGINS` to your exact HTTPS domain (e.g., `https://clinic.example.org`).
- Terminate TLS (HTTPS) in front of Nginx or mount Let's Encrypt certificates into `deployment/nginx/`.
- Restrict `/swagger-ui.html` and `/v3/api-docs` in production if public API browsing is not desired (`SPRINGDOC_ENABLED=false`).
- Choose deployment mode: `SINGLE_ORG` (single clinic/hospital) or `MULTI_ORG` (multiple independent organizations).

## Database Backup & Restore
### Backup
```bash
docker compose -f deployment/docker-compose.yml exec -T db \
  mysqldump -u root -p"$MYSQL_ROOT_PASSWORD" --single-transaction --routines --triggers openhcms \
  | gzip > openhcms-backup-$(date +%Y%m%d-%H%M%S).sql.gz
```
Encrypt backups at rest before moving them off-server.

### Restore
```bash
gunzip -c openhcms-backup-YYYYMMDD-HHMMSS.sql.gz | \
  docker compose -f deployment/docker-compose.yml exec -T db \
  mysql -u root -p"$MYSQL_ROOT_PASSWORD" openhcms
```

## Updating
1. Back up the database.
2. Pull the updated source / release tag.
3. Rebuild and restart:
   ```bash
   docker compose -f deployment/docker-compose.yml --env-file deployment/.env up --build -d
   ```
4. Flyway applies any new migrations safely during backend startup.
