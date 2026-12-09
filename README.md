# Spring Books

A small learning REST API for managing books: create, list, view, update, and delete.
Each book has an ID, title, author, and read status. Data is stored in PostgreSQL;
Swagger UI provides an interactive API interface.

**Stack:** Java 21, Spring Boot 3.5, Spring Data JPA / Hibernate, PostgreSQL,
Swagger UI, and Maven Wrapper.

## Architecture

- `domain` — book model and domain exceptions.
- `application` — use cases, storage port, and application DTOs.
- `infrastructure` — JPA entities, repositories, mapping, and the storage adapter.
- `presentation` — REST controllers, HTTP DTOs, exception handling, and OpenAPI configuration.

The service accesses storage through `BookPersistencePort`; the JPA adapter implements
that contract. `security` and `crypto` are reserved for future extensions.

## Requirements

- JDK 21 available through `JAVA_HOME` or `PATH`.
- A running PostgreSQL server (default: `localhost:5432`).
- Internet access for the first Maven Wrapper build. A separate Maven installation is not required.
- Install NCALayer application https://ncl.pki.gov.kz/
- Also a valid eds

## Database setup

Run each statement separately as a PostgreSQL administrator:

```sql
CREATE USER books_student WITH PASSWORD 'books_local_password';
CREATE DATABASE spring_books_learning OWNER books_student;
CREATE DATABASE spring_books_learning_test OWNER books_student;
```

These are local development credentials. Hibernate creates the application tables.
Integration tests recreate tables in the dedicated test database.

## Run

Run commands from the project root.

### macOS / Linux

On first setup, copy `.env.example` to `.env` and adjust the database settings if needed:

```bash
cp .env.example .env
./run.sh
```

### Windows PowerShell

Set the connection variables in the current terminal before starting the application:

```powershell
$env:DB_URL="jdbc:postgresql://127.0.0.1:5432/spring_books_learning"
$env:TEST_DB_URL="jdbc:postgresql://127.0.0.1:5432/spring_books_learning_test"
$env:DB_USER="books_student"
$env:DB_PASSWORD="books_local_password"
.\mvnw.cmd spring-boot:run
```

The Windows command does not load `.env` automatically. Use the same environment
variables when launching from an IDE. Set `SERVER_PORT` to override the default port 8080.

- Swagger UI: http://localhost:8080/swagger-ui/index.html
- REST API: http://localhost:8080/api/books
- OpenAPI JSON: http://localhost:8080/v3/api-docs

Stop the application with **Ctrl+C**. Stored books remain in PostgreSQL.

## Tests

With PostgreSQL running and the test database configured, use `./test.sh` on macOS/Linux
or `.\mvnw.cmd test` in the configured Windows PowerShell terminal.
