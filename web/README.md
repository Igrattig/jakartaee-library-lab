# Публичная веб-версия лабораторной «Библиотека»

**Адрес:** https://library.108-165-184-144.sslip.io:8445/library/

Это тот же код из `../lab` (JPA + EJB + Jakarta Faces), развёрнутый на сервере рядом с сайтом по Ведьмаку.
Работает весь функционал: списки, добавление, изменение, удаление, валидация, бизнес-правило.
Данные общие для всех посетителей и хранятся в PostgreSQL.

## Как устроено

```
Интернет → Caddy (проект w4-letter, порт 8445, сертификат Let's Encrypt)
         → [сеть library-ingress] library-app:8080  GlassFish 8.0.5, официальный образ + JDBC-драйвер + library.war
         → [сеть internal]        db:5432           PostgreSQL 17 (без выхода наружу)
```

Отличия от локальной версии (накладываются только при сборке, `build-war.sh`; сам проект лабораторной не меняется):
- Jakarta Faces в режиме `Production`: посетители не видят отладочных страниц со стектрейсами;
- свои страницы ошибок: 404, «страница устарела» (истёкшая сессия), прочие ошибки.

Защита:
- наружу открыт только `/library` через Caddy;
- консоль администратора GlassFish (4848) слушает только 127.0.0.1 внутри контейнера;
- база в отдельной внутренней сети;
- пароли случайные, лежат в `secrets/` (в git не попадают) и передаются в контейнеры файлами, не через переменные окружения.

Пул `LibraryPool` и ресурс `jdbc/library` при первом запуске контейнера создаёт `glassfish/init.sh` через `asadmin`. Это те же шаги, что в README лабораторной (раздел 9).

## Развернуть с нуля (из этой папки)

Нужны Docker с Compose и работающий Caddy сайта по Ведьмаку (он принимает HTTPS на порту 8445).

```bash
docker network create library-ingress                 # сеть Caddy ↔ приложение (один раз)
mkdir -p secrets && chmod 700 secrets                 # пароли не хранятся в git
openssl rand -hex 24 > secrets/pg_superuser_password
openssl rand -hex 24 > secrets/library_db_password
chmod 644 secrets/*                                   # контейнеры читают файлы под своими пользователями
./build-war.sh && docker compose up -d --build
```

Дальше нужно подключить Caddy к сети `library-ingress` (в его compose-файле) и дописать в его Caddyfile блок из `caddy-site.caddy`.
Проверить конфигурацию и применить: `caddy validate`, затем `caddy reload`.

Проверка: `python3 tests/e2e.py https://library.108-165-184-144.sslip.io:8445/library/`, затем `./reset-data.sh`.

## Команды (из этой папки)

| Задача | Команда |
|---|---|
| Обновить после изменений в коде `../lab` | `./build-war.sh && docker compose up -d --build library` |
| Вернуть исходные данные (7 авторов, 11 книг) | `./reset-data.sh` |
| Состояние | `docker compose ps` |
| Логи приложения | `docker compose logs -f library` |
| Остановить | `docker compose down` (данные в томе `library-lab_pgdata` сохраняются) |
| Удалить вместе с данными | `docker compose down -v` |

Первый запуск контейнера `library` занимает около минуты: создаётся домен, настраиваются пул и ресурс, выполняется деплой.

## Связь с сайтом по Ведьмаку

- Блок сайта находится в Caddyfile сайта по Ведьмаку (на сервере: `~/agent-main/witcher4-ru-letter/deploy/Caddyfile`). Его копия — `caddy-site.caddy`.
- Применить изменения Caddyfile: `docker exec w4-letter-caddy-1 caddy reload --config /etc/caddy/Caddyfile --adapter caddyfile`.
- Caddy и приложение связаны отдельной сетью `library-ingress`. Она создаётся один раз командой `docker network create library-ingress` и объявлена внешней в обоих compose-файлах. В общую сеть сайта по Ведьмаку библиотека не входит.
- Сервис называется `library`, а не `app`: имя сервиса — это DNS-имя в каждой его сети, и `app` совпало бы с бэкендом сайта по Ведьмаку.
