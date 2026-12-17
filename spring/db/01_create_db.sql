-- =====================================================================
--  Задание 1. Шаг 1 из 2: пользователь и база данных.
--  Выполнять под суперпользователем postgres, подключившись к базе postgres.
--
--  pgAdmin: Servers → PostgreSQL → Databases → postgres → Query Tool.
--    ВАЖНО: выполняйте команды ПО ОДНОЙ — выделите строку с CREATE ROLE и нажмите F5,
--    затем выделите строку с CREATE DATABASE и снова F5. Если выполнить обе сразу,
--    PostgreSQL ответит «CREATE DATABASE cannot run inside a transaction block».
--  psql:  psql -U postgres -d postgres -f 01_create_db.sql   (так можно целиком)
--
--  Если нужно начать заново, выполните (тоже по одной команде):
--    DROP DATABASE IF EXISTS spring_library;
--    DROP ROLE IF EXISTS spring_library_user;
-- =====================================================================

CREATE ROLE spring_library_user WITH LOGIN PASSWORD 'spring_library_pass';

CREATE DATABASE spring_library OWNER spring_library_user;
