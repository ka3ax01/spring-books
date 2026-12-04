# Учебный проект: каталог книг

Java 21, Spring Boot 3.5.16, Spring Data JPA, PostgreSQL и Swagger UI (springdoc 2.10.1).
Интерфейс для работы с API — Swagger. Все книги хранятся в PostgreSQL.

## Запуск на этом компьютере

Postgres.app уже установлен. Его сервер должен работать на 127.0.0.1:5432.

Откройте Terminal в папке проекта:

```bash
cd "/Users/rabbanimukhanbediya/Documents/Codex/2026-12-04/new-chat/outputs/spring-books"
./run.sh
```

Дождитесь строки `Started SpringBooksApplication`, затем откройте:

- Swagger: http://localhost:8080/swagger-ui/index.html
- Описание OpenAPI в JSON: http://localhost:8080/v3/api-docs
- Список книг: http://localhost:8080/api/books

Остановка — **Ctrl+C** в терминале с приложением. Данные в базе сохранятся.

Для первого запуска на другом компьютере сначала установите JDK 21 и PostgreSQL,
запустите PostgreSQL и выполните `./scripts/setup-db.sh`.
Скрипт создаст `.env`, отдельную роль и две базы, если их ещё нет.
Администратор подключения по умолчанию — пользователь операционной системы.
При необходимости задайте `PGUSER` и `PGPASSWORD` для администратора PostgreSQL.

Maven устанавливать отдельно не нужно: `mvnw` — Maven Wrapper, который загружает
зафиксированную версию Maven. Первый запуск требует интернета.
`run.sh` и `test.sh` загружают переменные из `.env` и выбирают установленный JDK 21 на macOS,
если `JAVA_HOME` ещё не задан. Внешний Tomcat устанавливать не нужно.

## Первое занятие: пройти весь путь данных

1. В Swagger раскройте **POST /api/books** → **Try it out**.
2. Отправьте:

```json
{
  "title": "Изучаем Java",
  "author": "Кэти Сьерра",
  "read": false
}
```

3. Нажмите **Execute**. Ответ **201** содержит созданную книгу и её `id`.
4. Выполните **GET /api/books**: книга появится в списке.
5. Выполните **GET /api/books/{id}** с полученным `id`.
6. В **PUT /api/books/{id}** отправьте все три поля и поменяйте `read` на `true`.
7. Проверьте результат через GET.
8. Перезапустите приложение и повторите GET: книга останется в PostgreSQL.
9. Выполните **DELETE /api/books/{id}** — ответ **204**, без тела.
10. Повторите GET с удалённым id — ответ **404**.

Попробуйте пустое название, отсутствие поля `read`, слишком длинного автора
или некорректный JSON: сервер вернёт **400** с пояснением.

| Метод | Путь | Результат |
|---|---|---|
| GET | /api/books | 200: все книги, сортировка по id |
| GET | /api/books/{id} | 200: книга; 404: отсутствует |
| POST | /api/books | 201: созданная книга, заголовок Location |
| PUT | /api/books/{id} | 200: полностью обновлённая книга; 404: отсутствует |
| DELETE | /api/books/{id} | 204: удалено; 404: отсутствует |

## Как читать код

Путь одного запроса:

`Swagger → BookController → BookService → BookRepository → PostgreSQL`

- `SpringBooksApplication` — точка запуска. `@SpringBootApplication` включает настройку Spring.
- `BookController` — HTTP-маршруты. `@RequestBody` преобразует JSON в Java-объект.
- `BookRequest` — DTO (Data Transfer Object), входные данные. Это Java record.
  `@Valid` запускает проверку `@NotBlank`, `@Size`, `@NotNull`.
- `BookService` — операции с книгами. `@Transactional` объединяет действия в транзакцию.
  При изменении книги Hibernate отслеживает её состояние и сохраняет изменения при commit.
- `BookRepository` — доступ к данным. Spring Data JPA создаёт реализацию интерфейса.
- `Book` — entity, то есть отображение строки таблицы на объект Java.
  `@Id` обозначает ключ, `@GeneratedValue` поручает его генерацию базе.
- `ApiExceptionHandler` — централизованные JSON-ответы об ошибках.
- `application.yml` — адрес сервера, подключение к базе, параметры JPA и Swagger.

Spring создаёт компоненты и передаёт их зависимости в конструкторы.
JPA — стандарт работы с объектами базы; Hibernate — его реализация;
JDBC-драйвер PostgreSQL обеспечивает соединение с сервером.
Swagger UI показывает документацию и отправляет обычные HTTP-запросы.

В маленьком примере entity возвращается прямо в ответе.
Таблица создаётся Hibernate автоматически через `ddl-auto: update`.
В производственном проекте схему обычно меняют миграциями, а ответы отделяют DTO.

## PostgreSQL и IntelliJ IDEA

Откройте в IntelliJ папку проекта или файл `pom.xml` как Maven-проект.
В **File → Project Structure → Project SDK** выберите **Temurin 21**.
В настройках Maven используйте **Maven Wrapper**, а JDK импортера/запуска — **Project JDK**.

Проще всего запускать через встроенный Terminal командой `./run.sh`.
Для запуска main-класса кнопкой Run добавьте переменные из `.env` в Environment variables
конфигурации запуска: IntelliJ не читает `.env` автоматически во всех конфигурациях.

Параметры подключения к PostgreSQL:

| Параметр | Значение |
|---|---|
| Host | 127.0.0.1 |
| Port | 5432 |
| Database | spring_books_learning |
| User | books_student |
| Password | DB_PASSWORD из локального файла .env |

Тесты работают с отдельной базой `spring_books_learning_test`.
Роль создана без прав SUPERUSER, CREATEDB и CREATEROLE.
В `.env.example` указан пароль для локального учебного примера; `.env` исключён из Git.
Postgres.app на этом Mac может разрешать локальный вход без проверки пароля:
само наличие пароля роли ещё не означает, что сервер его проверяет.

Проверить реальные строки можно через psql:

```bash
source scripts/env.sh
PGPASSWORD="$DB_PASSWORD" psql -h 127.0.0.1 -U "$DB_USER" -d spring_books_learning
```

Затем в psql:

```sql
SELECT id, title, author, read FROM books ORDER BY id;
```

Выход из psql: `\q`.

## Тесты и сборка

```bash
./test.sh
source scripts/env.sh
./mvnw package
```

Четыре интеграционных теста проверяют полный CRUD, валидацию,
ошибки JSON/id и доступность Swagger/OpenAPI на настоящем PostgreSQL.
Тестовый профиль пересоздаёт таблицы в тестовой базе — используйте отдельную базу для тестов.

Для запуска собранного JAR:

```bash
source scripts/env.sh
java -jar target/spring-books-0.0.1-SNAPSHOT.jar
```

## Небольшие задания

1. Проследите POST в коде и найдите место генерации id.
2. Поменяйте максимальную длину названия и проверьте ошибку через Swagger.
3. Добавьте поиск по автору: метод репозитория и GET-параметр контроллера.
4. Добавьте год издания: поле entity, поле DTO и проверку значения.
5. Объясните, почему PUT должен получать все поля и чем 201 отличается от 200.

## Если запуск не получается

- **Connection refused** — запустите сервер в Postgres.app.
- **Database does not exist** — выполните `./scripts/setup-db.sh`.
- **Password authentication failed** — проверьте `.env`. Скрипт настройки не меняет пароль существующей роли.
- **Port 8080 already in use** — укажите `SERVER_PORT=8081` в `.env`, затем откройте Swagger на порту 8081.
- **Unsupported class file / неверный JDK** — проверьте `JAVA_HOME` и Project SDK.
- **404 на /** — используйте полный путь `/swagger-ui/index.html`.

## Официальные источники

Выбранная ветка Spring Boot 3.5 совместима с JDK 21;
springdoc 2.10.x совместим с Spring Boot 3.5.x.

- [Требования Spring Boot 3.5](https://docs.spring.io/spring-boot/3.5/system-requirements.html)
- [Таблица совместимости springdoc](https://springdoc.org/v2/faq.html)
