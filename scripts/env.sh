#!/usr/bin/env bash
# Shared environment setup. Source this script from the calling shell.
if [ -n "${ZSH_VERSION:-}" ]; then
  PROJECT_SCRIPT="${(%):-%x}"
else
  PROJECT_SCRIPT="${BASH_SOURCE[0]}"
fi
PROJECT_DIR="$(cd "$(dirname "$PROJECT_SCRIPT")/.." && pwd)"
cd "$PROJECT_DIR"
if [ -f .env ]; then
  set -a
  source .env
  set +a
fi
# Select Java 21 without changing the environment of other projects.
if [ -z "${JAVA_HOME:-}" ] && [ -x /usr/libexec/java_home ]; then
  JAVA_HOME="$(/usr/libexec/java_home -v 21)"
  export JAVA_HOME
fi
if [ -n "${JAVA_HOME:-}" ]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
if [ -x /Applications/Postgres.app/Contents/Versions/latest/bin/psql ]; then
  export PATH="/Applications/Postgres.app/Contents/Versions/latest/bin:$PATH"
fi
if [ -z "${DB_PASSWORD:-}" ]; then
  echo 'Сначала выполните ./scripts/setup-db.sh или создайте .env по .env.example.' >&2
  exit 1
fi
