#!/bin/bash
# Выполняется официальным образом GlassFish перед каждым запуском сервера (custom/init.sh).
# При первом запуске контейнера: драйвер → пул LibraryPool → ресурс jdbc/library → деплой WAR.
# Те же шаги, что в лабораторной делаются в консоли администратора (README, раздел 5–6).
# Все шаги повторяемые: если прошлый запуск оборвался, настройка просто продолжится.
set -euo pipefail

MARKER="${PATH_GF_DOMAIN}/.library-configured"
if [ -f "${MARKER}" ]; then
    echo "library: домен уже настроен, пропускаю"
    exit 0
fi

DB_PASSWORD="$(cat /run/secrets/library_db_password)"
HTTP="configs.config.server-config.network-config.protocols.protocol.http-listener-1.http"

cp /opt/gfinstall/app/postgresql.jar "${PATH_GF_DOMAIN}/lib/"
asadmin start-domain "${AS_DOMAIN_NAME}"
trap 'asadmin stop-domain "${AS_DOMAIN_NAME}" >/dev/null 2>&1 || true' EXIT   # не оставлять сервер при ошибке

# Консоль администратора (4848) — только изнутри контейнера; соседние контейнеры её не видят
asadmin set configs.config.server-config.network-config.network-listeners.network-listener.admin-listener.address=127.0.0.1

if ! asadmin list-jdbc-connection-pools | grep -qx LibraryPool; then
    asadmin create-jdbc-connection-pool \
        --datasourceclassname org.postgresql.ds.PGSimpleDataSource --restype javax.sql.DataSource \
        --property "user=library_user:password=${DB_PASSWORD}:serverName=db:portNumber=5432:databaseName=library" \
        LibraryPool
fi
if ! asadmin list-jdbc-resources | grep -qx jdbc/library; then
    asadmin create-jdbc-resource --connectionpoolid LibraryPool jdbc/library
fi
asadmin ping-connection-pool LibraryPool

# За обратным прокси (Caddy, HTTPS): схема берётся из X-Forwarded-Proto, чтобы redirect вёл на https://
asadmin set "${HTTP}.scheme-mapping=X-Forwarded-Proto"
asadmin set "${HTTP}.xpowered-by=false"

asadmin deploy --force=true --name library --contextroot library /opt/gfinstall/app/library.war
asadmin stop-domain "${AS_DOMAIN_NAME}"
trap - EXIT
touch "${MARKER}"
echo "library: домен настроен, приложение задеплоено"
