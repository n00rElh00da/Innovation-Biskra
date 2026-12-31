# Innovation Biskra

Innovation Biskra is a university innovation-platform project. It is intended to help users register project ideas, track their progress, and submit projects, patents, and startups for administrative review. Approved records are intended to appear in a public directory while confidential information remains private.

> **Project status:** Implementation phases 1–4 are complete. API mode supports authenticated, private attachments for projects, patents, and startups; only allowlisted summaries of approved records are public. Broader automated workflow coverage and deployment validation remain pending. This project is not production-ready.

## What the platform is designed to do

### Users and administrators

The approved design has two authenticated roles:

- **USER** — manages their profile and their own innovation records.
- **ADMIN** — manages institution catalogs, reviews submissions, and accesses institutional metrics.

Public visitors are not an application role; they can browse approved public summaries only.

### Main workflows

- Register and manage innovation profiles.
- Create projects and track development progress separately from review status.
- Submit projects, patents, and startups for administrative review.
- Record decisions and revision requests in review history.
- Browse approved innovations in a public directory.
- View dashboards, filter records, and export only data the current user is authorized to access.
- Select faculties, departments, and laboratories from administrator-managed catalogs.
- Include external collaborators without creating accounts for them.

These workflows are being implemented in phases; see the status table below for what is currently connected.

### Privacy and publication rules

- New accounts are intended to activate immediately; account activation is separate from submission review.
- Approval automatically publishes only an allowlisted summary when a distinct public-safe title was supplied before submission. A separate optional public abstract is shown only when supplied.
- Private working titles, full descriptions, technical specifications, reports, contact details, patent filing data, and attachments remain private, including after approval.
- Users can view/export only their own authorized data; administrators can view/export institution-wide data.
- Each private attachment is limited to 25 MiB; only signature-checked PDF, PNG, and JPEG files are accepted.

## Current implementation

| Area | Available now |
|---|---|
| Frontend | Next.js App Router screens support selectable browser mock mode and API mode. API mode uses backend sessions for authentication, profiles, private records, reviews, private attachment upload/download, dashboards, authorized CSV exports, and safe public summaries. |
| Backend | Java 21 / Spring Boot 4.2.1 implements session authentication, `USER`/`ADMIN` authorization, domain APIs, private attachment upload/download/deletion, safe public projections, dashboard metrics, exports, health endpoints, safe errors, and OpenAPI. |
| Database and files | PostgreSQL/Flyway stores accounts, private records, review history, and JDBC sessions. MongoDB stores attachment metadata; file bytes are stored under a configurable private filesystem root. |
| Tests | Backend unit and Testcontainers integration tests cover authentication, domain ownership, reviews, dashboard/export scopes, public-field isolation, upload validation, attachment authorization, and download headers. Integration tests require Docker Engine. |
| Production deployment | Not implemented. There is no production Compose stack, Nginx configuration, or systemd service yet. |

The API public directory returns only approved, allowlisted summaries and excludes legacy approved records until they have a separate public-safe title. API-mode attachments are private even after approval; only the owner or an administrator can access them. Uploads and deletion are limited to draft or rejected records. Use API mode for multi-user workflows, but do not expose the service as production-ready until broader workflow tests and deployment validation are complete.

## Technology

| Component | Technology |
|---|---|
| Frontend | Next.js 16, React 19, TypeScript, Tailwind CSS |
| Backend | Spring Boot 4.2.1, Java 21, Maven Wrapper |
| Relational database | PostgreSQL with Flyway migrations |
| Document database | MongoDB with schema validation and indexes |
| Integration testing | JUnit and Testcontainers |
| Planned deployment | Docker Compose and Nginx; Ubuntu 24.04 is the reference host |

## Run the frontend demo

### Requirements

- Node.js 20.9 or newer
- npm

### Start

```sh
cd frontend
npm ci
npm run dev
```

Open [http://localhost:3000](http://localhost:3000). The example environment file is [`frontend/.env.example`](frontend/.env.example); the intended default is `NEXT_PUBLIC_DATA_MODE=mock`.

Demo-only accounts:

| Account | Password |
|---|---|
| `inventor@demo.dz` | `demo1234` |
| `admin@demo.dz` | `demo1234` |

These credentials and the client-side route checks are for the local prototype only. They are not suitable for a deployed service.

### Run the frontend against the backend

Start PostgreSQL, MongoDB, and Spring Boot as described below. Copy `frontend/.env.example` to `frontend/.env.local`, set `NEXT_PUBLIC_DATA_MODE=api`, and keep `NEXT_PUBLIC_API_BASE_URL=http://localhost:8000/api/v1` for local development. The backend's `CORS_ALLOWED_ORIGINS` must include the exact frontend origin, normally `http://localhost:3000`. Restart Next.js after changing environment variables.

Register accounts through the UI; newly registered accounts are immediately active `USER`s. To create an administrator, use the trusted database promotion procedure in [`backend/README.md`](backend/README.md). API mode does not use the demo credentials.

## Run the backend foundation

The backend is optional for viewing the frontend demo. To start it separately, you need:

- JDK 21
- PostgreSQL and MongoDB running locally
- Docker Engine only if you also want to run the Testcontainers integration tests

The backend Maven Wrapper is included, so a separate Maven installation is not required.

### Start local development databases with Docker

These commands create persistent local development databases and bind their ports to loopback. The example PostgreSQL password is for local development only.

```sh
docker run --detach --name innovation-postgres \
  --env POSTGRES_DB=innovation \
  --env POSTGRES_USER=innovation_app \
  --env POSTGRES_PASSWORD=local-dev-only \
  --publish 127.0.0.1:5432:5432 \
  --volume innovation-postgres-data:/var/lib/postgresql/data \
  postgres:17-alpine

docker run --detach --name innovation-mongo \
  --publish 127.0.0.1:27017:27017 \
  --volume innovation-mongo-data:/data/db \
  mongo:8.0
```

If these named containers already exist, start them instead:

```sh
docker start innovation-postgres innovation-mongo
```

### Start Spring Boot

In a second terminal, use the commands for your shell:

```powershell
cd backend
$env:DB_PASSWORD = 'local-dev-only'
$env:MONGODB_URI = 'mongodb://localhost:27017/innovation'
.\mvnw.cmd spring-boot:run
```

```sh
cd backend
export DB_PASSWORD='local-dev-only'
export MONGODB_URI='mongodb://localhost:27017/innovation'
./mvnw spring-boot:run
```

Flyway applies the initial PostgreSQL migration at startup. MongoDB collections, validators, and indexes are initialized by the backend. Configuration variables and defaults are documented in [`backend/README.md`](backend/README.md).

When the backend is running:

- Health: [http://localhost:8000/actuator/health](http://localhost:8000/actuator/health)
- OpenAPI JSON: [http://localhost:8000/api/openapi](http://localhost:8000/api/openapi)
- Swagger UI: [http://localhost:8000/api/docs](http://localhost:8000/api/docs)

The API documentation is served at `/api/openapi`; it includes the currently implemented authentication, profile, project, patent/startup, review, dashboard, export, public-safe publication, and attachment endpoints.

## Build and test the backend

From the `backend/` directory, with JDK 21 available:

```powershell
.\mvnw.cmd test
.\mvnw.cmd package
```

On macOS/Linux, use `./mvnw` in place of `.\mvnw.cmd`.

Run PostgreSQL/MongoDB integration tests with Docker Engine running:

```powershell
.\mvnw.cmd verify -Pintegration-tests
```

## Repository layout

```text
frontend/   Next.js prototype and browser mock services
backend/    Spring Boot backend foundation
docs/
  api/      REST API contract
  architecture/
            requirements, architecture, authorization, and frontend gap analysis
  database/ data ownership and relational ER diagram
```

## Architecture and project documents

- [Requirements and confirmed decisions](docs/architecture/requirements-analysis.md)
- [System architecture and implementation status](docs/architecture/system-architecture.md)
- [Frontend/backend gap analysis](docs/architecture/frontend-backend-gap-analysis.md)
- [Authorization matrix](docs/architecture/authorization-matrix.md)
- [REST API contract](docs/api/api-contract.md)
- [Database ownership and schema design](docs/database/data-ownership.md)
- [PostgreSQL ER diagram](docs/database/er-diagram.md)
- [Frontend notes and known limitations](frontend/README.md)
- [Backend setup and configuration](backend/README.md)

## Roadmap

1. ~~Implement authentication and server-side authorization.~~
2. ~~Implement domain APIs and connect the frontend.~~
3. ~~Implement safe public summaries for approved projects, patents, and startups without exposing confidential details.~~
4. ~~Implement authorized binary uploads with the agreed 25 MiB per-file limit and private storage.~~
5. Expand automated frontend/API workflow tests and verify dashboard/export permissions.
6. Validate production deployment on the selected hosting target, including HTTPS, persistent storage, backups, and operations.

See the architecture documents for the approved data, privacy, authorization, and deployment requirements. A Docker-compatible host and persistent storage are required by the planned container deployment; the application is not intended to run on every arbitrary host.
