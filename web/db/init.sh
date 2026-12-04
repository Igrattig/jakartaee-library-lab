#!/bin/sh
# Первичная инициализация PostgreSQL (выполняется один раз, пока том с данными пуст).
# Запускает скрипты задания 3 из ../lab/db и задаёт library_user случайный пароль.
set -eu

DB_PASSWORD="$(cat /run/secrets/library_db_password)"

psql -v ON_ERROR_STOP=1 -U postgres -d postgres -f /lab-db/01_create_db.sql
psql -v ON_ERROR_STOP=1 -U postgres -d postgres -v pw="${DB_PASSWORD}" <<'SQL'
ALTER ROLE library_user PASSWORD :'pw';
ALTER ROLE library_user SET statement_timeout = '10s';
SQL
psql -v ON_ERROR_STOP=1 -U postgres -d library -f /lab-db/02_schema_and_data.sql
