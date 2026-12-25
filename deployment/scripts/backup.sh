#!/usr/bin/env bash
set -euo pipefail

# OpenHCMS MySQL Backup Script
# Usage: ./deployment/scripts/backup.sh [output_dir]

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DEPLOY_DIR="$(dirname "$SCRIPT_DIR")"
ENV_FILE="${DEPLOY_DIR}/.env"
OUT_DIR="${1:-${DEPLOY_DIR}/backups}"

if [[ ! -f "$ENV_FILE" ]]; then
  echo "Error: ${ENV_FILE} not found. Copy .env.example to .env first." >&2
  exit 1
fi

set -a
# shellcheck disable=SC1090
source "$ENV_FILE"
set +a

mkdir -p "$OUT_DIR"
TIMESTAMP="$(date -u +%Y%m%dT%H%M%SZ)"
BACKUP_FILE="${OUT_DIR}/openhcms-${MYSQL_DATABASE:-openhcms}-${TIMESTAMP}.sql.gz"

echo "Creating compressed backup: ${BACKUP_FILE}"
docker compose -f "${DEPLOY_DIR}/docker-compose.yml" --env-file "$ENV_FILE" exec -T db \
  mysqldump -u root -p"${MYSQL_ROOT_PASSWORD}" --single-transaction --routines --triggers --hex-blob \
  "${MYSQL_DATABASE:-openhcms}" | gzip > "$BACKUP_FILE"

sha256sum "$BACKUP_FILE" > "${BACKUP_FILE}.sha256"
echo "Backup complete. Checksum written to ${BACKUP_FILE}.sha256"
