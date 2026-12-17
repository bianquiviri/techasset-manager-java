#!/usr/bin/env bash
set -euo pipefail
# Lightweight DB connectivity check (no secrets printed). Uses psql if available.

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

if [[ -f ".env" ]]; then
  set -a; . ./.env; set +a
fi

DB_URL="${DB_URL:-jdbc:postgresql://localhost:${DB_PORT:-5433}/${DB_NAME:-identity_engine}}"
DB_USER="${DB_USER:-identity_user}"
DB_PASSWORD="${DB_PASSWORD:-}"

HOST="$(printf '%s' "$DB_URL" | sed -E 's#jdbc:postgresql://([^:/]+).*#\1#')"
PORT="$(printf '%s' "$DB_URL" | sed -E 's#jdbc:postgresql://[^:/]+:([0-9]+).*#\1#')"
DB_NAME_PARSED="$(printf '%s' "$DB_URL" | sed -E 's#jdbc:postgresql://[^/]+/([^?]+).*#\1#')"

echo "DB_URL=$DB_URL"
echo "DB_USER=$DB_USER"
echo "DB_PASSWORD=***"

if command -v pg_isready >/dev/null 2>&1; then
  pg_isready -h "$HOST" -p "$PORT" -U "$DB_USER" -d "$DB_NAME_PARSED" || true
fi

if ! command -v psql >/dev/null 2>&1; then
  echo "psql not installed; TCP port check only."
  if command -v nc >/dev/null 2>&1; then
    nc -vz "$HOST" "$PORT"
  fi
  exit 0
fi

export PGPASSWORD="$DB_PASSWORD"
psql "host=$HOST port=$PORT dbname=$DB_NAME_PARSED user=$DB_USER connect_timeout=5" -v ON_ERROR_STOP=1 -c 'select current_user, current_database();'
