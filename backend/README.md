# Innovation Biskra backend foundation

This is the Java 21 / Spring Boot 4.2.1 API foundation. It provides environment-based database configuration, Flyway-managed PostgreSQL institution catalogs, MongoDB document validators and indexes, health endpoints, safe problem responses, request correlation IDs, and generated OpenAPI documentation.

This phase intentionally does not implement authentication, user/project APIs, or deployment. Do not expose this foundation as a production service until the approved authentication and authorization phase is complete.

## Requirements

- JDK 21
- Docker Engine with Compose for database-backed integration tests
- No global Maven install is needed; use the checked-in Maven Wrapper

## Local configuration

Configure these environment variables before starting the backend:

| Variable | Purpose |
|---|---|
| `DATABASE_URL` | PostgreSQL JDBC URL; defaults to `jdbc:postgresql://localhost:5432/innovation` |
| `DB_USER` | PostgreSQL application user; defaults to `innovation_app` |
| `DB_PASSWORD` | Required PostgreSQL application password |
| `MONGODB_URI` | Required MongoDB connection URI |
| `SERVER_ADDRESS` | Bind address; defaults to loopback |
| `SERVER_PORT` | HTTP port; defaults to `8000` |
| `SPRING_PROFILES_ACTIVE` | Use `prod` in a container; local is the default profile |

The application uses Flyway for PostgreSQL DDL and validates Hibernate mappings; it never uses Hibernate schema update. Database credentials must be supplied through the environment or deployment secrets, not committed to source.

## Run and test

From this directory in PowerShell:

```powershell
$env:DB_PASSWORD = '<local-password>'
$env:MONGODB_URI = 'mongodb://localhost:27017/innovation'
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

Run the Testcontainers-backed PostgreSQL/MongoDB integration test when Docker is available:

```powershell
.\mvnw.cmd verify -Pintegration-tests
```

The API document is served at `/api/openapi` and Swagger UI at `/api/docs`. Actuator exposes only `/actuator/health` and `/actuator/info`; health details are suppressed.
