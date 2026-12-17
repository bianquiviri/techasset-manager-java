#!/usr/bin/env bash
set -euo pipefail

# Runs the Identity Reconciliation Engine natively (no Docker).
# Loads variables from .env (if present), then starts Spring Boot.
#
# Usage:
#   cp .env.example .env   # edit DB_PASSWORD / DB_URL / DB_USER as needed
#   ./scripts/run-app.sh            # mvn spring-boot:run (default)
#   ./scripts/run-app.sh --jar      # run packaged JAR (builds if missing)
#   ./scripts/run-app.sh --demo     # enable demo profile

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

MODE="mvn"
PROFILE="${SPRING_PROFILES_ACTIVE:-}"
for arg in "$@"; do
  case "$arg" in
    --jar) MODE="jar" ;;
    --demo) PROFILE="demo" ;;
    --help|-h)
      echo "Usage: $0 [--jar] [--demo]"; exit 0 ;;
    *) echo "Unknown argument: $arg" >&2; exit 2 ;;
  esac
done

if [[ -f ".env" ]]; then
  echo "Loading environment from .env"
  set -a
  # shellcheck disable=SC1091
  . ./.env
  set +a
else
  echo "No .env file found (using current environment / application defaults)." >&2
  echo "Tip: cp .env.example .env and set DB_PASSWORD." >&2
fi

# Required for real PostgreSQL auth (app also enforces via env/config).
if [[ -z "${DB_PASSWORD:-}" ]]; then
  echo "ERROR: DB_PASSWORD is not set." >&2
  echo "Set it in .env or export DB_PASSWORD before running." >&2
  exit 1
fi

export DB_URL="${DB_URL:-jdbc:postgresql://localhost:5433/identity_engine}"
export DB_USER="${DB_USER:-identity_user}"
export SERVER_PORT="${SERVER_PORT:-8080}"
export SPRING_PROFILES_ACTIVE="${PROFILE:-${SPRING_PROFILES_ACTIVE:-}}"

# Prefer Java 21+ when JAVA_HOME is not set (project targets Java 21).
if [[ -z "${JAVA_HOME:-}" ]]; then
  if command -v /usr/libexec/java_home >/dev/null 2>&1; then
    JAVA_HOME_CANDIDATE="$(/usr/libexec/java_home -v 21 2>/dev/null || true)"
    if [[ -n "$JAVA_HOME_CANDIDATE" ]]; then
      export JAVA_HOME="$JAVA_HOME_CANDIDATE"
      export PATH="$JAVA_HOME/bin:$PATH"
    fi
  elif [[ -d "/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home" ]]; then
    export JAVA_HOME="/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home"
    export PATH="$JAVA_HOME/bin:$PATH"
  fi
fi

echo "DB_URL=$DB_URL"
echo "DB_USER=$DB_USER"
echo "DB_PASSWORD=***"
echo "SERVER_PORT=$SERVER_PORT"
echo "SPRING_PROFILES_ACTIVE=${SPRING_PROFILES_ACTIVE:-<none>}"
echo "JAVA=$(command -v java || true)"

if [[ "$MODE" == "jar" ]]; then
  JAR_FILE="$(ls -1 target/identity-reconciliation-engine-*.jar 2>/dev/null | grep -v original | head -n 1 || true)"
  if [[ -z "$JAR_FILE" ]]; then
    echo "Packaged JAR not found; building..."
    mvn -DskipTests package
    JAR_FILE="$(ls -1 target/identity-reconciliation-engine-*.jar 2>/dev/null | grep -v original | head -n 1)"
  fi
  echo "Starting JAR: $JAR_FILE"
  exec java -jar "$JAR_FILE"
else
  echo "Starting with Maven (spring-boot:run)..."
  if [[ -n "${SPRING_PROFILES_ACTIVE:-}" ]]; then
    exec mvn spring-boot:run -Dspring-boot.run.profiles="$SPRING_PROFILES_ACTIVE"
  fi
  exec mvn spring-boot:run
fi
