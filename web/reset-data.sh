#!/usr/bin/env bash
# Возвращает исходные данные (7 авторов, 11 книг): заново выполняет скрипт задания 3 в контейнере БД.
set -euo pipefail
cd "$(dirname "$0")"
docker compose exec -T db psql -v ON_ERROR_STOP=1 -q -U postgres -d library -f /lab-db/02_schema_and_data.sql
echo "Данные сброшены к исходным"
