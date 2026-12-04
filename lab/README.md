# Практическая работа №1 — приложение «Библиотека» на Jakarta EE

Трёхслойное приложение: **PostgreSQL → JPA-сущности → EJB → Jakarta Faces**.
Каталог авторов и их книг с добавлением, редактированием и удалением.
Вёрстка адаптивная: страницы удобно открывать и с телефона.

**Работающая веб-версия:** https://library.108-165-184-144.sslip.io:8445/library/
(тот же код на GlassFish 8 + PostgreSQL, данные общие для всех посетителей).

Проверено на стенде: **GlassFish 8.0.5** (Jakarta EE 11) + **JDK 21** + **PostgreSQL 17** + драйвер **pgJDBC 42.7.15**.
Пул соединений создан и приложение задеплоено **через консоль администратора** (как требует задание).
Сквозной тест прошёл: 34 проверки (CRUD, валидация, бизнес-правило, кириллица).

---

## 1. Что где лежит (задания 3–6)

| Задание | Что сделано | Файлы |
|---|---|---|
| **3. Модель и скрипт БД** | Предметная область «Библиотека»: `author` (ФИО, страна, год рождения) 1 ──< N `book` (название, жанр, год издания, страниц, автор). 7 авторов, 11 книг | `db/01_create_db.sql`, `db/02_schema_and_data.sql` |
| **4. Слой данных** | Java Beans `Author`, `Book` с аннотациями JPA (`@Entity`, `@Id`, `@OneToMany`/`@ManyToOne`, `@NamedQuery`) и Bean Validation; единица персистентности `libraryPU` на JTA-ресурсе `jdbc/library` | `src/main/java/ru/lab/library/entity/`, `src/main/resources/META-INF/persistence.xml` |
| **5. Бизнес-слой** | Сессионные EJB `@Stateless` `AuthorService`, `BookService`: чтение, добавление, изменение, удаление в транзакциях контейнера. Бизнес-правило: **нельзя удалить автора, у которого есть книги** (`BusinessException`) | `src/main/java/ru/lab/library/service/` |
| **6. Представление** | Jakarta Faces (Facelets) + CDI-бины `AuthorBean`, `BookBean`: списки, формы добавления и редактирования, удаление, сообщения об ошибках на русском | `src/main/java/ru/lab/library/web/`, `src/main/webapp/*.xhtml` |

Путь запроса (пригодится на защите):

```
Браузер → FacesServlet → authors.xhtml → #{authorBean.authors}
       → AuthorBean (CDI, @ViewScoped) → @EJB AuthorService (@Stateless, транзакция JTA)
       → EntityManager (JPA / EclipseLink) → JDBC-ресурс jdbc/library → пул LibraryPool → PostgreSQL
```

---

## 2. Что установить

| Программа | Где взять | Замечания |
|---|---|---|
| **JDK 21** (Eclipse Temurin) | https://adoptium.net/temurin/releases/?version=21 → Windows x64 **.msi** | В установщике включи пункт **Set JAVA_HOME variable**. GlassFish 8 требует JDK 21 или новее |
| **PostgreSQL** | https://www.postgresql.org/download/windows/ → установщик EDB | Подойдёт любая актуальная версия. Компоненты: Server, **pgAdmin 4**, Command Line Tools (если pgAdmin не поставился — https://www.pgadmin.org/download/). Запомни пароль пользователя `postgres`, порт оставь **5432** |
| **GlassFish 8.0.5** | https://glassfish.org/download → *Eclipse GlassFish 8.0.5, Jakarta EE **Platform** 11* (`glassfish-8.0.5.zip`, не Web Profile) | Распакуй в **`C:\glassfish8`** (путь без пробелов и кириллицы) |
| **Драйвер PostgreSQL** | https://jdbc.postgresql.org/download/ → `postgresql-42.7.x.jar` | Понадобится в шаге 4 |
| **IntelliJ IDEA** | https://www.jetbrains.com/idea/download/ | См. раздел 3 |

Проверка в `cmd`: `java -version` должен показать `21` (или новее).

---

## 3. IDE

**Рекомендую IntelliJ IDEA.** Для этого проекта хватает бесплатных возможностей: Java + Maven.
Студентам JetBrains бесплатно даёт полную (Ultimate) версию: https://www.jetbrains.com/academy/student-pack/.
В ней удобнее работать с JPA, Faces и базой данных, но для лабораторной это не обязательно.

Альтернативы: **Apache NetBeans** или **Eclipse IDE for Enterprise Java and Web Developers** (обе бесплатные).

> ⚠️ По условию **нельзя деплоить из IDE**. Не добавляй GlassFish в IDE как сервер запуска.
> IDE нужна только чтобы редактировать код и собирать WAR. Деплой выполняется через консоль администратора (шаг 6).

Открыть проект: **File → Open →** папка `lab` (где лежит `pom.xml`) → **Trust Project**.
Если IDEA спросит JDK: **File → Project Structure → SDK → 21**.

---

## 4. База данных (задание 3) — в pgAdmin

1. Открой pgAdmin → **Servers → PostgreSQL** (введи пароль `postgres`) → **Databases → postgres** → правый клик → **Query Tool**.
2. Открой файл `db/01_create_db.sql` (иконка папки в Query Tool).
   **Выполняй по одной команде:** выдели строку `CREATE ROLE …` → **F5**, затем строку `CREATE DATABASE …` → **F5**.
   *(Если выполнить обе сразу, будет ошибка «CREATE DATABASE cannot run inside a transaction block».)*
3. Правый клик на **Databases → Refresh**, появится база **library**. Правый клик на **library → Query Tool**.
4. Открой `db/02_schema_and_data.sql` и выполни **целиком** (F5). Внизу должна появиться таблица «сколько книг у каждого автора» (7 строк).
   Скрипт сам переключается на пользователя `library_user`, поэтому его можно запускать из-под `postgres`.

Вариант через консоль (`psql` из `C:\Program Files\PostgreSQL\<версия>\bin`):
```
psql -U postgres -d postgres -f db\01_create_db.sql
psql -U library_user -d library -f db\02_schema_and_data.sql      (пароль library_pass)
```

---

## 5. Запуск GlassFish и подключение к БД (через консоль администратора)

### 5.1. Драйвер и запуск
1. Скопируй `postgresql-42.7.x.jar` в **`C:\glassfish8\glassfish\domains\domain1\lib\`**. Это нужно сделать **до** запуска сервера.
2. В `cmd`:
   ```
   C:\glassfish8\bin\asadmin start-domain
   ```
   Ожидаемый результат: `Command start-domain executed successfully.` Если Windows спросит про брандмауэр, разреши доступ.
3. Открой **http://localhost:4848**. Первая загрузка консоли занимает до минуты, пароль у `admin` по умолчанию пустой.

### 5.2. Пул соединений
**Resources → JDBC → JDBC Connection Pools → New…**

*Шаг 1 из 2:*
| Поле | Значение |
|---|---|
| Pool Name | `LibraryPool` |
| Resource Type | `javax.sql.DataSource` |
| Database Driver Vendor | `Postgresql` |

→ **Next**

*Шаг 2 из 2:*
- **Datasource Classname** подставится сам: `org.postgresql.ds.PGSimpleDataSource`.
- Внизу, в таблице **Additional Properties**, GlassFish заранее заполнит около 100 свойств.
  **Удали их все:** первая маленькая иконка над таблицей (**Select All**) → **Delete Properties**.
  ⚠️ Это обязательно. Среди них есть `URL` и `Url` со значением `jdbc:postgresql://localhost/`, и они перебивают порт и имя базы.
- Нажми **Add Property** 5 раз и заполни:

| Name | Value |
|---|---|
| `user` | `library_user` |
| `password` | `library_pass` |
| `serverName` | `localhost` |
| `portNumber` | `5432` |
| `databaseName` | `library` |

→ **Finish**. Затем открой **LibraryPool** в списке и нажми **Ping**. Должно появиться **Ping Succeeded**.

### 5.3. JDBC-ресурс
**Resources → JDBC → JDBC Resources → New…**: **JNDI Name** = `jdbc/library`, **Pool Name** = `LibraryPool` → **OK**.
(Имя `jdbc/library` указано в `persistence.xml`, оно должно совпадать.)

---

## 6. Сборка и деплой

### 6.1. Собрать WAR
- **IntelliJ IDEA:** справа вкладка **Maven → library → Lifecycle →** двойной клик **clean**, затем **package**.
- **или в `cmd`** из папки проекта: `mvnw.cmd clean package` (Maven скачается сам; нужен `JAVA_HOME`).

Результат: **`target\library.war`**.

### 6.2. Задеплоить через консоль администратора
**Applications → Deploy…** → **Packaged File to Be Uploaded to the Server** → выбери `target\library.war`.
**Application Name** заполнится сам (`library`), **Context Root** оставь пустым (будет `/library`) → **OK**.
В списке появится `library` (Engines: `ejb, web`). Нажми **Launch** или открой адрес:

### 👉 http://localhost:8080/library/

После изменений в коде пересобери WAR и в **Applications** нажми **Redeploy** у `library`
(или **Undeploy**, затем снова **Deploy…**).

Другие разрешённые способы деплоя (без IDE):
- скопировать `library.war` в `C:\glassfish8\glassfish\domains\domain1\autodeploy\`;
- `C:\glassfish8\bin\asadmin deploy target\library.war`.

---

## 7. Что показать преподавателю

1. pgAdmin: таблицы `author` и `book`, внешний ключ `book.author_id`.
2. Консоль GlassFish: пул `LibraryPool` (**Ping**), ресурс `jdbc/library`, приложение `library` (`ejb, web`).
3. В приложении:
   - **Авторы / Книги**: списки (у автора видно число книг);
   - **Добавить**: сохранить пустую форму → сообщения валидации («Укажите ФИО автора», «Выберите автора»…);
   - **Изменить**: поменять у книги автора, и счётчик книг у авторов изменится;
   - **Удалить** Пушкина → отказ по бизнес-правилу (у него есть книги); удалить Оруэлла → успешно (у него книг нет);
   - поменять строку в pgAdmin → обновить страницу, изменения видны сразу (общий кэш JPA отключён).

---

## 8. Если что-то не работает

| Симптом | Что сделать |
|---|---|
| `asadmin` пишет про версию Java / не стартует | Нужен JDK 21+: `java -version`; проверь `JAVA_HOME`. Можно указать JDK явно: в `C:\glassfish8\glassfish\config\asenv.bat` добавить строку `set AS_JAVA=C:\Program Files\Eclipse Adoptium\jdk-21…` |
| Ping: `password authentication failed for user "library_user"` | Неверный пароль, или в пуле остались свойства `URL`/`Url`: удали их (**Additional Properties**) → **Save** → **Ping** |
| Ping: `Class name is wrong or classpath is not set … PGSimpleDataSource` | Драйвер не в `domains\domain1\lib`. Скопируй и выполни `asadmin restart-domain` |
| Ping: `database "library" does not exist` / `connection refused` | Не выполнен скрипт 01, PostgreSQL не запущен или другой порт (проверь `portNumber`) |
| Деплой: ошибка про `jdbc/library` | Не создан JDBC-ресурс или опечатка в JNDI-имени (шаг 5.3) |
| В приложении: `permission denied for table author` | Таблицы создал `postgres`. В pgAdmin под `postgres` в базе `library` выполни `DROP TABLE book, author;` и запусти `02_schema_and_data.sql` заново |
| `CREATE DATABASE cannot run inside a transaction block` | В pgAdmin выполняй команды скрипта 01 по одной (выделить строку → F5) |
| Занят порт 8080 или 4848 | Останови программу, которая его занимает (например, другой веб-сервер или второй запущенный GlassFish) |
| 404 на `/library` | Приложение не задеплоено или другой Context Root (смотри в **Applications**) |
| Кракозябры в `psql` в консоли | Это только отображение в консоли: скрипт сам включает UTF-8. Удобнее работать в pgAdmin или выполнить `chcp 1251` перед `psql` |

Остановить сервер: `C:\glassfish8\bin\asadmin stop-domain`. Логи сервера: `C:\glassfish8\glassfish\domains\domain1\logs\server.log`.

---

## 9. Те же настройки сервера одной консолью (asadmin)

Если удобнее командная строка администратора, шаги 5.2, 5.3 и 6.2 делаются так:
```
cd C:\glassfish8\bin
asadmin create-jdbc-connection-pool --datasourceclassname org.postgresql.ds.PGSimpleDataSource --restype javax.sql.DataSource --property user=library_user:password=library_pass:serverName=localhost:portNumber=5432:databaseName=library LibraryPool
asadmin ping-connection-pool LibraryPool
asadmin create-jdbc-resource --connectionpoolid LibraryPool jdbc/library
asadmin deploy C:\путь\к\lab\target\library.war
```

---

## 10. Структура проекта

```
lab/
├── db/
│   ├── 01_create_db.sql              — пользователь и база (задание 3)
│   └── 02_schema_and_data.sql        — таблицы и данные (задание 3)
├── src/main/java/ru/lab/library/
│   ├── entity/  Author, Book         — слой данных, JPA (задание 4)
│   ├── service/ AuthorService, BookService, BusinessException — EJB (задание 5)
│   └── web/     AuthorBean, BookBean, Messages — бины Faces (задание 6)
├── src/main/resources/META-INF/persistence.xml
├── src/main/webapp/
│   ├── index.xhtml, authors.xhtml, author-form.xhtml, books.xhtml, book-form.xhtml
│   ├── WEB-INF/templates/layout.xhtml, web.xml, beans.xml
│   └── resources/css/style.css
├── pom.xml, mvnw, mvnw.cmd, .mvn/  — сборка Maven (WAR)
└── README.md
```

Рекомендация из задания про контроль версий: `git init`, затем `git add .`, `git commit -m "Лабораторная 1"` и публикация на GitHub.
Файл `.gitignore` уже лежит в проекте.
