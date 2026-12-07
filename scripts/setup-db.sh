#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
if [ ! -f .env ]; then cp .env.example .env; chmod 600 .env; fi
source scripts/env.sh
# Set PGUSER / PGPASSWORD externally to connect as a PostgreSQL administrator.
# Keep the password and permissions of an existing role unchanged.
psql -X -h 127.0.0.1 -p 5432 -d postgres -v ON_ERROR_STOP=1 \
  -v student_user="$DB_USER" -v student_password="$DB_PASSWORD" <<'SQL'
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L NOSUPERUSER NOCREATEDB NOCREATEROLE',
              :'student_user', :'student_password')
WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = :'student_user') \gexec
SELECT format('CREATE DATABASE %I OWNER %I', 'spring_books_learning', :'student_user')
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = 'spring_books_learning') \gexec
SELECT format('CREATE DATABASE %I OWNER %I', 'spring_books_learning_test', :'student_user')
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = 'spring_books_learning_test') \gexec
SQL
PGPASSWORD="$DB_PASSWORD" psql -X -h 127.0.0.1 -U "$DB_USER" \
  -d spring_books_learning -v ON_ERROR_STOP=1 -c 'SELECT current_database(), current_user;'
echo 'Готово. Запуск: ./run.sh; тесты: ./test.sh'
