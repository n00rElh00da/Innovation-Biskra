# Innovation Biskra - Proposed System Architecture

## Status

Phase 1 architecture approved. The Phase 2 backend foundation implementation is present; PostgreSQL/MongoDB integration verification, authentication, domain APIs, frontend integration, and deployment remain outstanding.

## Architecture choice

Use a modular monolith: one Spring Boot 4.2.1 application on Java 21, one versioned REST API, PostgreSQL as the relational source of truth, MongoDB for flexible project documents/reports, and private local filesystem storage for file bytes. The existing Next.js App Router application remains the user interface. Nginx is the only public application entry point.

```text
Browser
  | same-origin HTTP(S)
  v
Nginx :80/:443
  |-- /api/v1/* ------------------> Spring Boot :8000
  |                                   |-- PostgreSQL (private network)
  |                                   |-- MongoDB (private network)
  |                                   `-- private file storage
  `-- /* --------------------------> Next.js :3000
```

PostgreSQL and MongoDB listen only on loopback/internal container networks. The browser never connects directly to either database. In local development, Next.js and Spring Boot may run separately; use a local proxy or Nginx so browser API calls remain same-origin.

## Backend modules

Keep module boundaries inside the single application. Each module owns its controllers, request/response DTOs, services, repositories, validation, and tests as needed.

| Module | Responsibility |
|---|---|
| `auth` / `security` | Registration, login/logout, session, CSRF, role and resource authorization |
| `users` / `institutions` | User profiles, the two roles, admin-managed faculty/department/laboratory catalogs, account status |
| `projects` | Canonical project, keywords, collaborators, lifecycle, visibility and history |
| `inventors` | Public/private inventor profiles and expertise |
| `patents` | Patent records, inventor links, status and review history |
| `startups` | Startup, members, products/services, partners, labels and workflow |
| `reviews` | Admin decisions, required reasons, history and audit |
| `documents` / `files` | MongoDB flexible project documents, private file metadata and filesystem operations |
| `analytics` / `search` | Authorized database-backed metrics, filtering, pagination and CSV |
| `audit` / `common` | Append-only operational audit, correlation IDs, API errors and shared validation |

Use constructor injection, service-layer business logic, explicit DTOs, and Flyway migrations. Controllers must not expose JPA entities or Mongo documents. Keep file storage behind a small interface, but do not add object-storage infrastructure until needed.

## Authentication and request authorization

1. The browser submits registration/login through `/api/v1/auth/...` over the same-origin Nginx route.
2. Spring Security validates input, hashes passwords with BCrypt, applies rate limits, establishes a server-managed session, and sets an HttpOnly cookie. The cookie is Secure in HTTPS deployment, has an explicit expiry and suitable SameSite setting.
3. The frontend obtains the current DTO from `/api/v1/auth/me`; no password, session identifier, or access token is stored in `localStorage`. Newly registered accounts are immediately active and receive only `USER`. During registration/profile edits, faculty, department, and optional laboratory values are selected from active catalog APIs and validated against their parent IDs.
4. For state-changing requests, the frontend sends the server-issued CSRF token. Nginx forwards cookie and host/protocol headers; it does not perform authorization.
5. Each service checks the principal's role, resource ownership, institutional scope, allowed status transition, and confidentiality before reading or mutating data. `ownerId`, `adminId`, and role values supplied by the browser are ignored as authority.
6. Logout invalidates the server session and expires the cookie. A configurable SMTP adapter sends password-reset and notification email. Email verification is not an account-activation gate.

There are exactly two application roles: `USER` and `ADMIN`. `ADMIN` includes normal user capabilities plus account-management, institution-catalog management, review, institutional analytics, and export privileges. Student/researcher/faculty/department values describe the user or institution; they do not create additional roles. Bootstrap the first administrator through a one-time deployment command or protected initial-admin configuration, never through public registration. Audit later admin-role changes and prevent removal/demotion of the last active administrator.

The institutions module owns the hierarchy `faculty -> department -> laboratory`. It exposes only active catalog entries to registration/profile selectors. UI selectors cascade: changing a faculty clears the selected department/laboratory, and changing a department clears the laboratory. The backend validates each parent-child relationship on every write. Store IDs, not copied faculty/department/laboratory names, on user and project records so a catalog rename appears everywhere on the next read. The bootstrapped admin must configure at least one active faculty and department before users can complete registration; empty catalogs produce an explicit setup message, never a free-text fallback.

Only `ADMIN` may create, rename, archive, or delete catalog entries; every change is audited. A catalog item with existing profile/project references is archived (and active descendants are archived for a deleted faculty/department), hidden from new selections, and retained for existing associations/history. Physically delete only an unused entry. Reparent referenced departments/laboratories only through an explicit audited reassignment; otherwise reject the change.

## Domain workflow

Keep development progress (idea/prototype/pilot/commercialisation) separate from review state. A proposed canonical review lifecycle is:

```text
DRAFT -> SUBMITTED -> UNDER_REVIEW -> APPROVED
                                  `-> REJECTED
                                  `-> REVISION_REQUIRED -> SUBMITTED
```

Implement transitions in a transactional service method, record every decision as immutable business history, and reject invalid transitions. Do not allow a client to PATCH an arbitrary status. Preserve the existing UI vocabulary with a deliberate DTO mapping only where it does not conceal a real state. Account activation is immediate; project verification is the review workflow above.

An `APPROVED` project, patent, or startup is automatically included in its public directory. Do not use a second manual publication approval. Require a distinct public-safe title before submission; the internal working title remains private. Publish through a dedicated allowlisted summary projection (public title, type, domain, faculty, and an optional specifically authored public abstract). Full descriptions/objectives, internal titles, technical specifications, progress reports, member contact information, patent application details, and attachments remain private by default, including after approval. Public endpoints must select only approved columns and must never fetch private MongoDB documents.

## PostgreSQL/MongoDB consistency

PostgreSQL owns identities, permissions, canonical project/patent/startup records, relationships, current workflow status, and business history. MongoDB stores flexible technical specifications and progress reports using the PostgreSQL UUID as `projectId`. Do not claim cross-database transactions.

For operations that need a reliable Mongo update after a PostgreSQL commit, insert an outbox event in the same PostgreSQL transaction. A bounded in-process relay can retry idempotent Mongo upserts by event ID/project UUID and record completion or failure. Expose incomplete synchronization operationally; do not silently return success for a failed required write. Mongo references are validated against PostgreSQL in the service layer.

## File upload and download

1. An authenticated client sends one file per multipart request to a project-scoped upload endpoint.
2. The backend checks ownership/role and status, a configurable 25 MiB per-file limit, extension, detected MIME type, and file signature where practical. It assigns a random storage key and writes bytes to a configured private directory outside the web root.
3. MongoDB stores metadata only: project UUID, random storage key, original filename, content type, size, checksum, uploader, confidentiality, and timestamps.
4. A download request first loads metadata and checks access to the associated project. The backend streams the file with safe response headers; Nginx never serves the storage directory directly.
5. Deletion removes or tombstones metadata and bytes according to an auditable retention policy. Backup includes both metadata and private files.

Antivirus scanning is an integration point only unless a scanner is installed and verified. Keep upload size limits consistent across Next.js, Spring, and Nginx; allow for multipart overhead at the request boundary.

## API and error contract

Use `/api/v1`, JSON DTOs, Bean Validation, consistent error bodies, and centralized exception handling. Return safe errors without stack traces or database internals. Include request correlation IDs in logs and error responses.

Initial endpoint groups:

- `/auth/register`, `/auth/login`, `/auth/logout`, `/auth/me`, `/auth/change-password`
- `/users`, `/users/{id}`, `/users/{id}/status`, `/users/{id}/roles` (admin-only operations)
- `/projects`, `/projects/{id}`, `/projects/{id}/submit`, `/projects/{id}/history`, `/projects/{id}/collaborators`, `/projects/{id}/reports`
- `/inventors`, `/patents`, `/startups` and their resource-specific detail/submission endpoints
- `/admin/reviews`, `/admin/reviews/{id}/decision`
- `/analytics/overview`, `/analytics/projects`, `/analytics/patents`, `/analytics/startups`
- `/files/upload`, `/files/{id}/download`, `/files/{id}` (authorized delete)
- `/search/projects`, `/search/inventors`, `/search/patents`, `/search/startups`

Use page, size, sort, and validated filters on list endpoints. CSV export is a server endpoint that applies the same authorization and filters as the list query, selects only approved export fields, and mitigates spreadsheet formula injection.

## Portable deployment and operations

Docker Compose is the primary, host-independent deployment interface for hosts that support Docker Engine and Compose (or provide them through a Linux VM). Avoid fixed host-specific absolute paths: use named volumes and configurable settings for domain, public ports, secret files, and file-storage volume. A production Compose stack contains `nginx`, `frontend`, `backend`, `postgresql`, and `mongodb`, using private application/database networks and persistent database/file volumes. Publish only Nginx ports. Use non-root application containers, health checks, restart policies, an external environment file, and no credentials in images or source.

Nginx routes `/api/` to Spring and other paths to Next.js, adds forwarding/security headers, and sets request-size/time limits. Provide configurable TLS configuration for institutional deployment. Ubuntu 24.04 remains the academic reference host; a systemd unit manages the production Compose stack and enables restart after boot. On other Docker-compatible hosts, use their supported Compose startup/restart mechanism. Document backups, tested restores, migration/rollback, logs, and firewall ports.

This is portable across supported container hosts, not literally every possible host: a machine must be able to run Linux containers, provide persistent storage, and expose the configured HTTP(S) ports.

Expose only appropriately restricted liveness/readiness/health checks. Health should distinguish PostgreSQL, MongoDB, and storage failures without disclosing secrets. Keep actuator details private.

## Quality gates

- Flyway migration from an empty PostgreSQL database and Mongo validation/index initialization succeed.
- Unit tests cover services, validation and every state transition.
- Testcontainers integration tests cover PostgreSQL, MongoDB, migration, rollback and cross-database retry.
- Security tests cover unauthenticated access, role checks, ownership/IDOR, institution scope, CSRF, login rate limiting, and private file downloads.
- Playwright covers the real UI flows and expired-session handling.
- Docker builds and clean Compose startup, persistent data, graceful restart, Nginx routing, backup/restore are verified before claiming deployment readiness.

## Phase 2 foundation status

The `backend/` module currently provides the Java 21 Spring Boot foundation, environment-based configuration profiles, Flyway-managed institution catalog tables, MongoDB schema validation and indexes, restricted health endpoints, request IDs, safe API problem responses, OpenAPI configuration, and Testcontainers integration tests. Unit tests pass; integration execution remains pending because Docker Engine is unavailable in the current environment. This does not implement the authentication/security phase or establish production readiness.
