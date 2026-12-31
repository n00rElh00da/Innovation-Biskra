# Innovation Biskra backend

This is the Java 21 / Spring Boot 4.2.1 backend. It provides immediate user registration, password authentication, server-side sessions, `USER` and `ADMIN` authorities, profiles, projects, patents, startups, review workflows, scoped dashboards and CSV exports, safe public summary endpoints, private attachment APIs, Flyway-managed PostgreSQL schemas, MongoDB document validators and indexes, health endpoints, safe problem responses, request correlation IDs, and generated OpenAPI documentation.

Attachment bytes are stored on a private filesystem; MongoDB holds their metadata. Uploads are capped at 25 MiB per file and currently accept signature-checked PDF, PNG, and JPEG files. Broader frontend workflow automation and production deployment validation remain pending. Legacy approved records without a separate public title are excluded from publication. Do not treat the application as production-ready until the remaining testing and deployment phases are complete.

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
| `CORS_ALLOWED_ORIGINS` | Comma-separated exact browser origins; local defaults to `http://localhost:3000` |
| `FILE_STORAGE_ROOT` | Private attachment directory; defaults to `./var/private-files` from the backend process working directory. Required with the `prod` profile and must point to persistent private storage. |
| `SESSION_TIMEOUT` | Server-side session lifetime; defaults to `30m` |
| `SESSION_COOKIE_SECURE` | Secure-cookie flag; defaults to `false` locally and is always `true` with the `prod` profile |
| `SESSION_COOKIE_SAME_SITE` | Session-cookie SameSite value; defaults to `lax` |

The application uses Flyway for PostgreSQL DDL and validates Hibernate mappings; it never uses Hibernate schema update. Database credentials must be supplied through the environment or deployment secrets, not committed to source.

For production, set `FILE_STORAGE_ROOT` to a mounted persistent directory not served by the frontend or reverse proxy. The `prod` profile fails to start if this value is missing. Set the reverse proxy's request-body limit above 25 MiB (for example, at least 26 MiB) to allow multipart overhead; Spring enforces 25 MiB per file and 26 MiB per request.

## Authentication API

All auth routes are under `/api/v1/auth`:

| Method and path | Access | Purpose |
|---|---|---|
| `GET /csrf` | Public | Obtain the CSRF token required for state-changing requests |
| `POST /register` | Public, CSRF-protected | Create an immediately active `USER` account |
| `POST /login` | Public, CSRF-protected | Authenticate and create a server-side session |
| `GET /me` | Authenticated | Return the current account identity and role |
| `POST /logout` | Authenticated session, CSRF-protected | Invalidate the current session |

The session identifier is stored in an `HttpOnly` cookie; session data is stored in PostgreSQL. The `prod` profile enables the cookie's `Secure` flag. Browser clients must send credentials and the CSRF token in the `X-CSRF-TOKEN` header for `POST`, `PUT`, `PATCH`, and `DELETE` requests.

Registration never accepts a role: new accounts always receive `USER`. For initial administrator provisioning, first register the intended account, then have a trusted database operator promote that account:

```sql
UPDATE user_accounts
SET role = 'ADMIN'
WHERE email = lower('administrator@example.dz')
  AND is_active = TRUE;
```

Do not expose an administrator-promotion endpoint to public users. Login failures use a generic response and do not disclose whether an email is registered.

## Profile and domain APIs

All routes use the `/api/v1` base path. Unless marked public, they require a signed-in session. Ownership is derived from the authenticated principal; request bodies cannot assign a project/record owner or reviewer. A `USER` can access their own records, while an `ADMIN` can view institutional records and perform reviews.

| Method and path | Access | Purpose |
|---|---|---|
| `GET`, `PUT /profile` | Authenticated | Read/update the current account's profile |
| `GET`, `POST /projects` | Authenticated | List authorized projects/create a draft |
| `GET`, `PUT /projects/{id}` | Owner or admin | Read/update a project |
| `PATCH /projects/{id}/progress` | Owner or admin | Update project progress |
| `POST /projects/{id}/submit` | Owner or admin | Submit a project for review |
| `POST /projects/{id}/reviews` | Admin | Approve/reject a pending project |
| `GET`, `POST /patents` and `/startups` | Authenticated | List authorized records/create a draft |
| `GET`, `PUT /{kind}/{id}` (`kind=patents\|startups`) | Owner or admin | Read/update a record |
| `POST /{kind}/{id}/submit` | Owner or admin | Submit a record for review |
| `POST /{kind}/{id}/reviews` | Admin | Approve/reject a pending record |
| `GET /dashboard/me` | Authenticated | Status totals for the current user's projects, patents, and startups |
| `GET /dashboard/admin` | Admin | Institution-wide counts |
| `GET /exports/{projects\|patents\|startups}.csv` | Authenticated | Export data in the current user's authorization scope |
| `GET /public/innovations` | Public | Paginated, allowlisted summaries of approved projects, patents, and startups |
| `GET /public/innovations/{projects\|patents\|startups}/{id}` | Public | One approved public summary; no private detail fields |
| `POST /{projects\|patents\|startups}/{id}/attachments` | Owner or admin | Upload one multipart field named `file`; allowed only for draft/rejected records |
| `GET /files/{id}/download` | Owner or admin | Stream an attachment with safe download headers; access is logged |
| `DELETE /files/{id}` | Owner or admin | Tombstone attachment metadata and remove bytes; allowed only for draft/rejected records |

### Dashboard metric definitions

`GET /dashboard/me` returns the authenticated user's own project, patent, and startup totals, each broken down into draft, approved, pending, and rejected records. `GET /dashboard/admin` is restricted to administrators and returns institution-wide project status counts, active `USER` accounts, pending project/patent/startup reviews, patents with filing activity (`Filed`, `Under Evaluation`, or `Granted`), granted patents, registered startups, and startups with nonblank labels. Granted patents are included in the filing-activity count.

Active accounts are not inventor profiles. The current data model does not provide a normalized inventor-profile count, monthly submission history, or review-trend metric, so those metrics are not exposed. Dashboard aggregates have no separate CSV export; project, patent, and startup exports are independently restricted to the requesting user's records or the administrator's institutional scope.

Project and record writes have separate `publicTitle` and optional `publicAbstract` fields. A nonblank public title different from the private title is required before submission. Approval automatically makes the allowlisted summary public. The summary includes only its ID, record type, public title, optional public abstract, and project domain/faculty/category; internal titles, full descriptions, collaborators, patent filing data, startup details, review history, and attachments are omitted. Existing approved records without a public-safe title remain private.

The public listing accepts `type`, `domain`, `faculty`, `q`, `page`, and `size` filters. Public list/detail queries select only summary projections from approved records; no public detailed CSV endpoint is provided. CSV clients must send `Accept: text/csv`. Project CSV supports optional `faculty`, `domain`, `type`, `validation`, `from`, and `to` filters. Dashboard and private export scopes are enforced server-side.

Attachment metadata responses expose only `id`, `name`, `size`, `contentType`, and `uploadedAt`; storage keys and filesystem paths are never returned. Attachments remain private after approval. Deletion is limited to draft/rejected records, leaves a tombstone (`deletedAt`, `deletedBy`) for traceability, and removes the stored bytes immediately.

## Run and test

From this directory in PowerShell:

```powershell
$env:DB_PASSWORD = '<local-password>'
$env:MONGODB_URI = 'mongodb://localhost:27017/innovation'
$env:FILE_STORAGE_ROOT = '.\var\private-files'
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

Run the Testcontainers-backed PostgreSQL/MongoDB integration tests when Docker is available:

```powershell
.\mvnw.cmd -Pintegration-tests test failsafe:integration-test failsafe:verify
```

The API document is served at `/api/openapi` and Swagger UI at `/api/docs`. Actuator exposes only `/actuator/health` and `/actuator/info`; health details are suppressed.
