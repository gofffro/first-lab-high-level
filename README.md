# Проверка доступа

Консольное приложение на Kotlin проверяет права на иерархические ресурсы. Spring Data JPA через Hibernate хранит пользователей, ресурсы и разрешения во встроенной H2. Flyway управляет схемой при запуске. [История проекта](docs/README.md).

## Локальная сборка и тесты

Установите JDK 21 и запустите из корня проекта. Maven Wrapper скачает закреплённую версию Maven и зависимости при первой сборке. В PowerShell используйте `.\mvnw.cmd` вместо `./mvnw`.

```bash
./mvnw clean verify
bash scripts/build.sh
java -jar app.jar --login alice --password qwerty --action read --resource A.B.C --volume 10
bash scripts/test.sh
```

`./mvnw test` запускает тесты JUnit, включая интеграцию JPA, обновление прежней БД и повторный запуск после миграции. `./mvnw package` создаёт исполняемый `target/app.jar`. Скрипт `build.sh` также копирует его в корень для Docker, а `test.sh` запускает JUnit и проверки CLI. В Windows запускайте Bash-скрипты из Git Bash.

### Spring Boot и логирование

`CommandLineRunner` передаёт аргументы CLI, а `ExitCodeGenerator` возвращает код процесса. Spring Boot запускается без веб-сервера и баннера. Контейнер внедряет зависимости через конструкторы.

SLF4J и Logback записывают результат CLI и ошибки БД в `logs/access.log`. Путь можно изменить через `APP_LOG_FILE`. В консоль приложение выводит справку. Коды 9 и 10 обозначают ошибку подключения и запроса соответственно, 11 — сбой запуска, например несовпадение схемы, 127 — ошибку синтаксиса CLI.

Для запуска из Maven:

```bash
./mvnw spring-boot:run '-Dspring-boot.run.arguments=--login alice --password qwerty --action read --resource A.B.C --volume 10'
```

Для получения исходного кода завершения CLI используйте `java -jar`. Maven сообщает о ненулевом коде дочернего процесса как об ошибке своей команды.

## Хранение данных и миграции

| Сущность | Таблица | Особенности |
|---|---|---|
| `UserEntity` | `access_users` | Уникальное имя пользователя, соль и хеш пароля |
| `ResourceEntity` | `access_resources` | Уникальный путь и неотрицательный лимит |
| `PermissionEntity` | `access_permissions` | Связи `ManyToOne` с пользователем и ресурсом, уникальная комбинация этих ссылок и действия |

У всех трёх сущностей H2 генерирует первичный ключ `id`. Spring Data реализует `findByUsername`, `findAllByUserId`, `findByTitle` и `existsByTitle`. Адаптеры в `adapter/out/jpa` преобразуют результаты в модели, уже используемые сервисом. Порты и алгоритм проверки доступа из `application` сохранились. Загрузка разрешений заранее подтягивает ресурс, чтобы маппинг не зависел от открытой Hibernate-сессии.

- `V1__init.sql` создаёт таблицы и ограничения полей.
- `V2__add_relations.sql` добавляет внешние ключи и индекс по ресурсу.
- `V3__import_or_seed` переносит данные из прежних таблиц H2 или добавляет учебные данные по `db/seed.sql` для пустой базы. При переносе сохраняются изменённые лимиты, пароли и состав прав. Прежние таблицы остаются в файле. Новые записи после переноса находятся в таблицах `access_*`.

Flyway записывает версии в `flyway_schema_history`. Hibernate проверяет готовую схему через `ddl-auto=validate`. По умолчанию приложение открывает `./data/access.mv.db`. Для другой базы задайте `APP_DB_PATH` как абсолютный путь или путь с `./`, без расширения `.mv.db`. Первый обычный запуск сам создаёт или обновляет файл. Для отдельной инициализации запустите `java -jar target/app.jar --init-db` или `bash scripts/init-db.sh`. В новом файле доступны учебные пользователи `alice / qwerty` и `bob / secret`.

## Docker

```bash
bash scripts/build.sh
bash scripts/build-docker.sh first-lab-high-level:local
bash scripts/test-docker.sh first-lab-high-level:local
docker run --rm first-lab-high-level:local --login alice --password qwerty --action read --resource A.B.C --volume 10
echo $?
```

Образ содержит Java и fat JAR. Flyway создаёт и заполняет H2 при первом запросе к БД внутри контейнера. Ожидаемые коды в контейнере — 0 для успешного запроса, 5 для отказа и 1 для справки. Тест проверяет и текст справки.

Публичный репозиторий образов — [`gofffro/first-lab-high-level`](https://hub.docker.com/r/gofffro/first-lab-high-level).

## CI и CD

- `ci.yml` запускает сборку Maven, CodeQL, JUnit, проверку CLI и тест контейнера для PR в `main` и `lab7-spring-maven`.
- `cd.yml` запускается при push в `main`. Его также можно запустить вручную из `main`.
- Оба используют одну схему проверок. CodeQL анализирует Kotlin во время сборки и блокирует выпуск при сбое анализа или находках уровня `error`. Отчёт SARIF и результаты JUnit доступны в артефактах запуска.
- CD проверяет SHA коммита и контрольные суммы полученных файлов. Затем он собирает образ из проверенного JAR и запускает три сценария в контейнерах. После успешных проверок этот же образ публикуется с тегом `sha-<SHA>`. GitHub Release `build-<SHA>` содержит ссылку на образ, тот же fat JAR со встроенными миграциями, SHA коммита и контрольные суммы.
- Для Telegram используются `TELEGRAM_BOT_TOKEN` и `TELEGRAM_CHAT_ID`. CI отправляет результаты PR из этого репозитория. CD отправляет результаты проверок и публикации. Docker Hub использует `DOCKERHUB_USERNAME` и `DOCKERHUB_TOKEN`. Все четыре значения задаются в GitHub Repository Secrets. CodeQL использует встроенный токен Actions.

Для релизов этой версии достаточно скачать `app.jar` и запустить его из выбранного каталога. [GitHub Releases](https://github.com/gofffro/first-lab-high-level/releases)

```bash
java -jar app.jar --login alice --password qwerty --action read --resource A.B.C --volume 10
```
