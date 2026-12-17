# Практическая работа №2. Библиотека на Spring

Каталог авторов и книг из [первой работы](../lab/) перенесён на Spring Boot. У автора может быть несколько книг, у каждой книги ровно один автор. В обеих таблицах доступны просмотр, добавление, изменение и удаление. Если у автора есть книги, приложение объясняет, почему его нельзя удалить.

## Запуск с Docker

Нужны JDK 21 и Docker с Compose. В Windows запустите Docker Desktop. Все команды ниже выполняются из папки `spring`, где находится `pom.xml`. Maven Wrapper скачает Maven и зависимости при первом запуске.

В PowerShell выполните

```powershell
docker compose up -d
.\mvnw.cmd spring-boot:run
```

В Linux или macOS выполните

```bash
docker compose up -d
./mvnw spring-boot:run
```

Дождитесь строки `Started LibraryApplication` и откройте [каталог](http://127.0.0.1:8082/). Приложение использует встроенный Tomcat. В Docker работает только PostgreSQL 17 на порту 55432. При первом запуске Compose создаёт отдельную БД и выполняет [скрипт таблиц и данных](db/02_schema_and_data.sql). В ней будет 7 авторов и 11 книг.

Чтобы остановить приложение, нажмите Ctrl+C и выполните `docker compose down`. Данные сохранятся в томе Docker. Если порт 8082 занят, задайте переменную окружения `SERVER_PORT` перед запуском и откройте соответствующий адрес.

## Запуск с установленной PostgreSQL без Docker

1. В pgAdmin подключитесь к базе `postgres` от имени администратора. Выполните команды из [01_create_db.sql](db/01_create_db.sql) по одной. Они создают роль `spring_library_user` и базу `spring_library`.
2. В базе **spring_library** выполните [02_schema_and_data.sql](db/02_schema_and_data.sql) целиком. Повторный запуск удалит содержимое таблиц `book` и `author`. Не выполняйте скрипт в базе первой работы.
3. В [application.properties](src/main/resources/application.properties) замените порт 55432 на порт установленной PostgreSQL, обычно 5432. При индивидуальных настройках подключения укажите свои логин и пароль. Значения в проекте предназначены для локальной демонстрации.
4. Запустите приложение командой Maven Wrapper из предыдущего раздела, пропустив команду Docker. В IDE можно открыть `pom.xml` как Maven-проект и запустить `LibraryApplication.main` на JDK 21.

## Как выполнены задания

| № | Реализация | Файлы |
|---|---|---|
| 1 | Модель «автор — книги», внешний ключ, индекс, ограничения и начальные данные | [db](db/) |
| 2 | JavaBeans Author и Book с аннотациями JPA и Bean Validation. Hibernate проверяет схему при запуске | [entity](src/main/java/ru/lab/library/entity/), [настройки](src/main/resources/application.properties) |
| 3 | Spring создаёт сервисы с `@Service` и управляет транзакциями через `@Transactional`. Сервисы используют EntityManager, проверяют существование записей и связи | [service](src/main/java/ru/lab/library/service/) |
| 4 | Spring MVC обрабатывает GET для страниц и POST для изменений. Thymeleaf выводит таблицы, формы и сообщения об ошибках | [web](src/main/java/ru/lab/library/web/), [templates](src/main/resources/templates/) |
| 5 | Spring Boot запускает приложение. Сквозной тест обращается к HTTP и проверяет результат операций в каталоге | [LibraryApplication](src/main/java/ru/lab/library/LibraryApplication.java), [crud.py](tests/crud.py) |

## Проверка

В запущенном приложении добавьте автора и книгу, затем попробуйте удалить автора. Появится сообщение о связанных книгах. Укажите у книги другого автора, проверьте счётчики в таблице и удалите освободившегося автора.

Автоматическая проверка выполняет этот сценарий и проверяет валидацию. Запустите во втором терминале из папки `spring` при работающем приложении на порту 8082. Нужен Python 3 без дополнительных библиотек.

```bash
python3 tests/crud.py
```

В Windows используйте `py -3 tests/crud.py`. Тест создаёт временные записи с уникальными именами и удаляет их после проверки.

Чтобы собрать исполняемый JAR, выполните `./mvnw clean package` (Windows — `.\mvnw.cmd clean package`). При запущенной БД приложение можно запустить командой `java -jar target/library-spring-1.0.0.jar`.
