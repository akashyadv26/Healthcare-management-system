#!/usr/bin/env bash
set -euo pipefail

# OpenHCMS MySQL Restore Script
# Usage: ./deployment/scripts/restore.sh <path-to-backup.sql.gz>

if [[ $# -ne 1 ]]; then
  echo "Usage: $0 <path-to-backup.sql.gz>" >&2
  exit 1
fi

BACKUP_FILE="$1"
if [[ ! -f "$BACKUP_FILE" ]]; then
  echo "Error: Backup file not found: ${BACKUP_FILE}" >&2
  exit 1
fi

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DEPLOY_DIR="$(dirname "$SCRIPT_DIR")"
ENV_FILE="${DEPLOY_DIR}/.env"

if [[ ! -f "$ENV_FILE" ]]; then
  echo "Error: ${ENV_FILE} not found." >&2
  exit 1
fi

if [[ -f "${BACKUP_FILE}.sha256" ]]; then
  echo "Verifying SHA-256 checksum..."
  sha256sum -c "${BACKUP_FILE}.sha256"
fi

set -a
# shellcheck disable=SC1090
source "$ENV_FILE"
set +a

echo "Restoring ${BACKUP_FILE} into database ${MYSQL_DATABASE:-openhcms}..."
gunzip -c "$BACKUP_FILE" | docker compose -f "${DEPLOY_DIR}/docker-compose.yml" --env-file "$ENV_FILE" exec -T db \
  mysql -u root -p"${MYSQL_ROOT_PASSWORD}" "${MYSQL_DATABASE:-openhcms}"

echo "Restore complete."
