# Innovation Biskra - API Contract (Phase 1)

## Contract conventions

- Base path: `/api/v1`.
- JSON request/response bodies use camelCase. IDs are UUIDs.
- Browser calls are same-origin through Nginx. Use server-managed sessions; the session cookie is HttpOnly and Secure in HTTPS deployment. Mutating requests require a CSRF token.
- Only roles `USER` and `ADMIN` exist. Registration always creates an active `USER`; no request accepts a role.
- Pagination response:

```json
{
  "content": [],
  "page": 0,
  "size": 20,
  "totalElements": 0,
  "totalPages": 0,
  "sort": ["createdAt,desc"]
}
```

- Errors use a stable problem response and never include stack traces, SQL text, database hostnames, secrets, or confidential field values:

```json
{
  "type": "about:blank",
  "title": "Validation failed",
  "status": 400,
  "code": "VALIDATION_ERROR",
  "detail": "One or more fields are invalid.",
  "fieldErrors": [{"field": "email", "code": "INVALID_FORMAT"}],
  "requestId": "..."
}
```

Use `400` for invalid input, `401` for no/expired session, `403` for insufficient permission, `404` for missing or undiscoverable resources, `409` for duplicate/conflicting state, `413` for oversized uploads, `415` for unsupported content, `429` for rate limits, and `5xx` for safe generic server failures.

## Authentication and accounts

| Method / path | Access | Contract |
|---|---|---|
| `GET /auth/csrf` | Public | Obtain the CSRF token needed for state-changing requests. |
| `POST /auth/register` | Public | Body: `firstName`, `lastName`, `email`, `password`, `phone`, academic status, faculty/department/speciality/level and optional laboratory. Creates `USER` with `ACTIVE` account state immediately. Duplicate email returns a generic conflict without exposing account-sensitive details. |
| `POST /auth/login` | Public | Body: `email`, `password`. Sets the session cookie and returns the current-user DTO. Incorrect email/password use the same response. Apply configurable rate limiting. |
| `POST /auth/logout` | Authenticated + CSRF | Invalidates server session and expires cookie. |
| `GET /auth/me` | Authenticated | Returns `id`, `name`, `email`, `role`, `accountStatus`, and permitted profile fields. |
| `POST /auth/password-reset-requests` | Public | Body: `email`. Always returns a generic accepted response; SMTP sends a single-use expiring link only for eligible accounts. |
| `POST /auth/password-resets` | Public | Body: `token`, `newPassword`. Token is single-use, stored hashed, expires, and invalidates existing sessions on success. |
| `PUT /users/me` | Authenticated | Updates permitted academic/profile fields. Cannot change ID, role, account status, or password. |
| `GET /admin/users` | `ADMIN` | Paginated, filtered institutional user list; omit credentials and unnecessary sensitive fields. |
| `PATCH /admin/users/{id}/status` | `ADMIN` | Body: `ACTIVE` or `DISABLED`; audited. Cannot disable the last active admin. |
| `PATCH /admin/users/{id}/role` | `ADMIN` | Body: `USER` or `ADMIN`; audited. Cannot elevate through `/users/me` or demote the last active admin. |

SMTP is configured through deployment secrets/settings, not hard-coded. New-account activation does not wait for an email-verification message.

## Institution catalogs

Faculties, departments, and laboratories are administered in the admin dashboard. Catalog names are stored once and referenced by stable IDs from users/projects; do not duplicate the names in profile or project rows. The UI uses dependent selectors and never asks users to type catalog names.

| Method / path | Access | Contract |
|---|---|---|
| `GET /institutions/faculties` | Public | Active faculties only; used by registration. |
| `GET /institutions/faculties/{facultyId}/departments` | Public | Active departments belonging to the selected faculty. |
| `GET /institutions/departments/{departmentId}/laboratories` | Public | Active laboratories belonging to the selected department. |
| `GET /admin/institutions/catalog` | `ADMIN` | Full catalog, including archived rows and parent relationships, for the admin dashboard. |
| `POST /admin/institutions/faculties` | `ADMIN` | Create a faculty with unique code/name. |
| `PATCH /admin/institutions/faculties/{id}` | `ADMIN` | Rename/update an existing faculty; stable ID means labels update across all reads. |
| `DELETE /admin/institutions/faculties/{id}` | `ADMIN` | Archive a referenced faculty and its active descendants; physically remove only if unused. |
| `POST /admin/institutions/departments` | `ADMIN` | Create a department with a valid faculty ID. |
| `PATCH /admin/institutions/departments/{id}` | `ADMIN` | Rename; reparent only when there are no dependent users/projects/laboratories, otherwise return `409` and require explicit reassignment. |
| `DELETE /admin/institutions/departments/{id}` | `ADMIN` | Archive if referenced and archive active laboratories; otherwise physically remove. |
| `POST /admin/institutions/laboratories` | `ADMIN` | Create a laboratory with a valid department ID. |
| `PATCH /admin/institutions/laboratories/{id}` | `ADMIN` | Rename; reparent only when no users reference it, otherwise return `409` and require explicit reassignment. |
| `DELETE /admin/institutions/laboratories/{id}` | `ADMIN` | Archive if referenced; physically remove only if unused. |

All catalog changes are audited. Catalog administration is available from `/admin/institutions`. A faculty/department change clears dependent selections in the UI. The backend independently validates `facultyId -> departmentId -> laboratoryId` on registration and profile updates. Archived entries are omitted from new selection lists but remain available for historical display and joins; show an archived marker on existing assignments. Renames appear everywhere by resolving the current catalog row. If no active faculty/department exists yet, registration explains that the catalog is being configured and does not offer free-text fallbacks.

Catalog create/rename/archive requires explicit authorization. `DELETE` returns `200` with `{ "id": "...", "archived": true }` for a referenced record, or `204` when an unused record is physically removed. Archiving a parent archives active descendants in the same transaction. A department/laboratory with references cannot be moved to another parent until those references are explicitly reassigned.

Catalog DTOs contain stable `id`, `code`, `name`, `isActive`, and the applicable `facultyId`/`departmentId`. User profile writes send selected IDs; the backend confirms the department belongs to the submitted faculty and the optional laboratory belongs to that department. Persist the department and optional laboratory on the user, deriving the faculty from the department. Profile responses include the joined faculty/department/laboratory IDs and current display names. Project affiliation stores selected faculty and optional department IDs (no copied names); validate the same parent relationship.

## Projects

| Method / path | Access | Contract |
|---|---|---|
| `GET /projects` | Authenticated | `USER`: own records. `ADMIN`: institution scope. Supports page/size/sort and filters `q`, `facultyId`, `departmentId`, `domain`, `type`, `status`, `from`, `to`. |
| `POST /projects` | `USER` or `ADMIN` | Creates a draft owned by the principal. Body contains private `title`, public-safe `publicTitle`, private description/objectives, optional public abstract, domain, type, selected `facultyId` and optional `departmentId`, keywords, launch date, progress stage, and optional collaborators. |
| `GET /projects/{id}` | Owner or `ADMIN` | Returns full authorized detail. Other users cannot access by guessing the UUID. |
| `PUT /projects/{id}` | Owner or `ADMIN` | Edit only in `DRAFT` or `REVISION_REQUIRED`; server validates fields and status. |
| `POST /projects/{id}/submit` | Owner or `ADMIN` | Allowed from `DRAFT` or `REVISION_REQUIRED`; records a status event. |
| `GET /projects/{id}/history` | Owner or `ADMIN` | Ordered, immutable review/status history. |
| `PUT /projects/{id}/specification` | Owner or `ADMIN` | Validated flexible technical document stored in MongoDB; PostgreSQL project UUID is the reference. |
| `POST /projects/{id}/reports` | Owner or `ADMIN` | Creates an append-only progress report document in MongoDB. |
| `POST /projects/{id}/collaborators` | Owner or `ADMIN` | Adds a registered member by `userId` or an external member by name and optional contact/affiliation. Exactly one identity form is allowed. External collaborators receive no account/access. |
| `DELETE /projects/{id}/collaborators/{membershipId}` | Owner or `ADMIN` | Removes an allowed membership with history/audit. |

Owner/admin IDs and current status are never accepted as authority from the request. Progress stage is separate from review lifecycle status.

`publicTitle` is required before submission and must not contain confidential details. `publicAbstract` is an optional, deliberately separate, public-facing text field. The UI must explain that these fields become public when the record is approved; they must not be copied from the private working title/description. If the abstract is empty, the public summary omits it but may still show the public title and allowlisted classification fields.

## Patents and startups

| Method / path | Access | Contract |
|---|---|---|
| `GET /patents`, `GET /startups` | Authenticated | `USER`: own records. `ADMIN`: institution scope. Paginated and filterable. |
| `POST /patents`, `POST /startups` | Authenticated | Creates a draft owned by the principal. Body includes a private working title/name and a distinct public-safe title/name required before submission. Use explicit typed fields, not an unvalidated string map. |
| `GET /patents/{id}`, `GET /startups/{id}` | Owner or `ADMIN` | Full authorized details. |
| `PUT /patents/{id}`, `PUT /startups/{id}` | Owner or `ADMIN` | Updates only allowed editable states. |
| `POST /patents/{id}/submit`, `POST /startups/{id}/submit` | Owner or `ADMIN` | Submits to admin review. |
| `GET /patents/{id}/history`, `GET /startups/{id}/history` | Owner or `ADMIN` | Immutable status/review history. |

Patents include inventors as profile references, filing organization/date/number and filing state; those filing details remain private in public responses. Keep university review state (`DRAFT`, `SUBMITTED`, `UNDER_REVIEW`, `APPROVED`, `REJECTED`, `REVISION_REQUIRED`) separate from filing state (`IN_PREPARATION`, `FILED`, `UNDER_EVALUATION`, `GRANTED`). Startups include members, sector, legal status, products/services, partners, support structure, and label data. Keep review state separate from legal status. Approval automatically publishes only an allowlisted summary.

## Admin review and publication

| Method / path | Access | Contract |
|---|---|---|
| `GET /admin/reviews` | `ADMIN` | Paginated queue across project, patent, and startup submissions; filters by type/date/status. |
| `POST /admin/reviews/{resourceType}/{id}/decision` | `ADMIN` | Body: `decision` (`APPROVE`, `REJECT`, `REQUEST_REVISION`) and optional `comment`. Rejection and revision requests require a non-empty comment. Actor ID comes from the session. |
| `GET /public/innovations` | Public | Approved project, patent, and startup summaries only. Filters by type/domain/faculty/query; pagination supported. |
| `GET /public/innovations/{type}/{id}` | Public | Approved summary DTO only. Never returns full description, technical documents, reports, contact details, filing data, or attachments. |

Approval automatically makes the summary eligible for public listing. No separate public-visibility decision is required. The public-safe title is required before submission; the abstract is optional and must be written for public disclosure. Do not fetch/serialize the private resource and then remove fields in the browser; select a summary projection server-side.

Proposed lifecycle:

```text
DRAFT -> SUBMITTED -> UNDER_REVIEW -> APPROVED
                                  |-> REJECTED
                                  `-> REVISION_REQUIRED -> SUBMITTED
```

Every transition runs in a transaction and appends a history event. Invalid transitions return `409`. Approval is the publication trigger for the safe summary; confidentiality of full details is unaffected.

## Files

| Method / path | Access | Contract |
|---|---|---|
| `POST /{resourceType}/{id}/attachments` | Owner or `ADMIN` | `resourceType` is `projects`, `patents`, or `startups`. Multipart upload, one file per request, max configurable 25 MiB per file. Initial allowed types: PDF, PNG, JPEG. Backend checks bytes, MIME/signature, filename safety, resource access and status. |
| `GET /files/{id}/download` | Owner or `ADMIN` | Authorized stream from private filesystem; safe `Content-Disposition` and `X-Content-Type-Options: nosniff`; audit access. |
| `DELETE /files/{id}` | Owner or `ADMIN` | Authorized deletion/tombstone subject to retention policy; audit event. |

Responses contain metadata only: `id`, safe display filename, size, content type, upload date. Never disclose filesystem paths or storage keys to clients.

## Analytics, search, and export

| Method / path | Access | Contract |
|---|---|---|
| `GET /analytics/overview` | Authenticated | `USER`: own metrics. `ADMIN`: institutional metrics. Metrics definitions and visibility are in `requirements-analysis.md`. |
| `GET /search/projects`, `/search/inventors`, `/search/patents`, `/search/startups` | Authenticated | Server-side query, filters, sorting and pagination, scoped to owner for `USER` and institution for `ADMIN`. |
| `GET /exports/projects`, `/exports/patents`, `/exports/startups` | Authenticated | Same filters/scope as corresponding list. `USER` exports own authorized records; `ADMIN` may export institutional fields permitted by policy. CSV is UTF-8, correctly quoted, and formula-injection-safe. |

Public visitors can browse the approved summary directory but cannot export detailed CSV data. Dashboard metrics must use database aggregate queries and the same visibility scope as record endpoints.

## OpenAPI and compatibility

Generate OpenAPI from controller DTOs and security configuration. Document authorization, request/response schemas, status codes, and transition rules for each endpoint. Keep the UI labels (`Pending`, `Approved`, etc.) behind a deliberate frontend mapping to canonical API states; update the UI to represent `UNDER_REVIEW` and `REVISION_REQUIRED` without allowing arbitrary status edits.
