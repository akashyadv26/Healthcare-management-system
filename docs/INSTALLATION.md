# OpenHCMS Installation Guide

## Prerequisites
- **Option A (Docker — Recommended for quick start):** Docker 24+ and Docker Compose v2+
- **Option B (Local development):**
  - Java 21 (OpenJDK)
  - Apache Maven 3.9+
  - Node.js 22+ and npm 10+
  - MySQL 8.0+

## Option A: Run with Docker Compose
1. Clone the repository and navigate to `deployment/`:
   ```bash
   cp deployment/.env.example deployment/.env
   ```
2. Edit `deployment/.env` and set strong random values for:
   - `MYSQL_ROOT_PASSWORD`
   - `DB_PASSWORD`
   - `JWT_SECRET` (at least 32 characters; e.g., `openssl rand -base64 48`)
   - `OPENHCMS_SETUP_TOKEN` (optional one-time bootstrap secret)
3. Start the stack:
   ```bash
   docker compose -f deployment/docker-compose.yml --env-file deployment/.env up --build -d
   ```
4. Open `http://localhost` (or your configured port). You will be guided to the one-time **Setup Wizard** to create your first organization and Platform Administrator account.

## Option B: Local Development Setup

### 1. Database (MySQL 8.x)
Create a UTF-8 (`utf8mb4`) database and user:
```sql
CREATE DATABASE openhcms CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'openhcms'@'localhost' IDENTIFIED BY 'change-me-local-only';
GRANT ALL PRIVILEGES ON openhcms.* TO 'openhcms'@'localhost';
FLUSH PRIVILEGES;
```

### 2. Backend (Spring Boot)
```bash
cd backend
export DB_URL="jdbc:mysql://localhost:3306/openhcms?useSSL=false&allowPublicKeyRetrieval=true&useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC"
export DB_USERNAME="openhcms"
export DB_PASSWORD="change-me-local-only"
export JWT_SECRET="$(openssl rand -base64 48)"
mvn spring-boot:run
```
Flyway automatically runs migrations from `database/migrations/` on startup.
The API listens on `http://localhost:8080`. Swagger UI: `http://localhost:8080/swagger-ui.html`.

### 3. Frontend (React + Vite)
```bash
cd frontend
npm install
npm run dev
```
The dev server runs on `http://localhost:5173` and proxies `/api` requests to `http://localhost:8080`.

## Running Automated Tests
- **Backend** (uses isolated in-memory H2 in MySQL mode — no running MySQL required):
  ```bash
  cd backend && mvn test
  ```
- **Frontend:**
  ```bash
  cd frontend && npm test
  ```

## Creating the First Organization & Administrator
OpenHCMS ships **no hardcoded default passwords or seed user accounts**.
1. Start the application.
2. Navigate to `/setup` (automatically redirected when uninitialized) or call `POST /api/v1/setup/initialize`.
3. Provide organization name, slug, type (`HOSPITAL`, `PRIVATE_CLINIC`, `NURSING_HOME`, `DIAGNOSTIC_CENTRE`, `DENTAL_CLINIC`, `PHYSIOTHERAPY_CENTRE`, `MULTI_SPECIALITY_CLINIC`, or `OTHER`), default language (`en`, `mr`, or `hi`), main branch name/code, and administrator credentials.
4. Once initialized, the setup endpoint permanently rejects further calls with HTTP `409 Conflict`.
