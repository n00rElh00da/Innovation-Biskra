# Innovation Biskra - Data Ownership and Database Design

## Source-of-truth matrix

| Data | PostgreSQL (authoritative) | MongoDB | Private filesystem |
|---|---|---|---|
| Identity, hashed credentials, role, account state | Yes | No | No |
| Academic profile, faculty/department/lab relationships | Yes; references catalog IDs | No | No |
| Canonical project title, owner, type, domain, dates, review state, visibility | Yes | Reference by `projectId` only | No |
| Project membership, keywords, review decisions and status history | Yes | No | No |
| Patent/startup core records, inventors/members, status history | Yes | No, unless a specifically approved flexible evaluation document is needed | No |
| Domain-specific, evolving project technical specification | Reference project in SQL; no copy of canonical status | Yes, `project_specs` | No |
| Structured progress reports | Project and author identities remain SQL-owned | Yes, `progress_reports` | No |
| File ownership, confidentiality, checksum, MIME, size, random storage key | Resource/user authorization remains SQL-owned | Yes, `attachments` metadata | File bytes only |
| Audit log, account changes, security events | Yes (append-only application semantics) | No | No |

Use a PostgreSQL UUID as the stable identifier in MongoDB. Do not create cross-database foreign keys or duplicate user/project canonical fields in MongoDB. Validate Mongo references against PostgreSQL in the application service.

## Proposed relational model

```text
faculties 1---* departments 1---* laboratories
users *---* roles                    (user_roles: USER or ADMIN)
departments 1---* users              (faculty is derived through department)
laboratories o|---o{ users
users 1---0..1 inventor_profiles
users 1---* projects                 (owner_id)
projects *---* users                 (project_members)
projects *---* external_collaborators (project_members)
projects *---* keywords              (project_keywords)
projects 1---* project_reviews
projects 1---* project_status_history
projects 1---* patents
patents *---* inventor_profiles      (patent_inventors)
projects 1---* startups
startups *---* users/external_collaborators (startup_members)
startups 1---* startup_products
startups 1---* startup_partners
users/projects 1---* audit_logs
```

### Core tables and constraints

- `users`: UUID, normalized unique email, `password_hash`, first/last name, phone, academic status/level, `department_id`, optional `laboratory_id`, account state, timestamps, optimistic `version`. Faculty is resolved from the selected department. Self-registration creates an immediately active `USER`; the request cannot select a role.
- `roles`, `user_roles`: exactly `USER` and `ADMIN`, with a uniqueness constraint on `user_roles.user_id` so every account has one role only. Admin inherits user operations and additionally manages accounts, reviews, institutional analytics, and exports. Bootstrap the first admin out-of-band and audit all subsequent role changes.
- `faculties`, `departments`, `laboratories`: admin-managed reference catalog with stable UUIDs, parent IDs, unique codes/names within the parent, `is_active`, timestamps, and `archived_at`. Departments require a faculty; laboratories require a department. Admin CRUD changes are audited. Store user `department_id` and optional `laboratory_id`; derive faculty through department to avoid duplicated affiliation. Project institutional attribution may store `faculty_id` and optional `department_id`, validated against the same hierarchy.
- `inventor_profiles`: unique inventor identity/profile, optionally linked to a platform user or an external collaborator, with expertise and active state. Deduplicate linked identities; this table is the basis for inventor metrics.
- `external_collaborators`: UUID, display name, optional email/affiliation, timestamps. Restrict PII to project/admin authorization and never return it through public summary DTOs.
- `projects`: UUID, owner FK, faculty FK, optional department FK, private working title, required public-safe title before submission, private description/objectives, domain/type, launch date, progress stage, `review_status`, optional public abstract, submission/approval timestamps, version. Approval automatically publishes only the public-safe fields; no second visibility/approval toggle is required. Do not copy private fields to MongoDB's public path.
- `project_members`: project FK plus exactly one of `user_id` or `external_collaborator_id`, member role, inviter, created timestamp; enforce with a check constraint. External collaborators do not authenticate and gain no project access.
- `keywords`, `project_keywords`: normalized many-to-many so filtering and SQL aggregation are reliable.
- `project_reviews`: project, decision, reason, acting admin, timestamps. There is no separate reviewer role or assignment workflow. Insert a new row per decision; do not overwrite decision history.
- `project_status_history`: append-only status changes with actor, prior/new states, timestamp, and reason.
- `patent_reviews`, `patent_status_history`, `startup_reviews`, `startup_status_history`: same append-only decision/history semantics for those resource types; reject/revision decisions require an admin comment.
- `patents`: project link where applicable, private working title/details/application number, public-safe title required before submission, filing date, organization, university `review_status`, separate legal `filing_status`, and optional public abstract. Approval publishes a summary only; application/registration details and attachments remain private by default. Unique application number where provided.
- `patent_inventors`: patent/inventor-profile association and inventor order/role.
- `startups`, `startup_members`, `startup_products`, `startup_partners`: startup identity, private working name/business details, public-safe name required before submission, sector, creation date, legal form, accompaniment, separate university `review_status` and legal status, and optional public abstract. Approval publishes only the allowlisted summary. Members may be users or external collaborators.
- `labels`, `startup_labels`: label identity, issuing/accompanying organization, award/status dates, and startup association.
- `audit_logs`: actor, action, entity type/UUID, outcome, timestamp, request correlation ID, and minimal safe metadata. Never include passwords, cookies, tokens, or confidential invention details.
- `outbox_events`: PostgreSQL event ID/type, aggregate UUID, payload/version, created/processed timestamps and retry state for idempotent Mongo synchronization.
- `password_reset_tokens`: user FK, hash of a random single-use token, expiry, consumed timestamp. Never store the reset token in plaintext.

Use `NOT NULL`, foreign keys, uniqueness, check constraints, and deletion policies deliberately. Institution parent-child relationships are validated on writes; a laboratory must belong to the user's selected department, and the department must belong to the selected faculty. Use `ON DELETE RESTRICT` for catalog foreign keys.

Catalog `DELETE` physically removes only unused rows. If an institution row is referenced, archive it instead, hide it from new selectors, and preserve all foreign keys/history. Archiving a faculty/department archives active descendants in the same transaction. Renames update every displayed name through joins without changing IDs. Do not cascade-delete user, project, or audit records. Reparent a department/laboratory only when it has no dependent references; otherwise require explicit reassignment and audit it.

Before the first public registration, the bootstrapped admin must populate at least one active faculty and department. Until then, registration displays an institution-catalog-not-configured state instead of accepting free-text affiliations.

## MongoDB collections

### `project_specs`

One current specification document per project: `projectId` (UUID string), `schemaVersion`, `technicalDomain`, methodology, technologies, expected results, technical requirements, `customAttributes`, and timestamps. Keep flexible domain-specific properties here; do not put project title, owner, visibility, or current status here.

### `progress_reports`

Append-only report records: report UUID, `projectId`, `authorId` (PostgreSQL UUID reference), title, description, progress percentage, achievements, challenges, next steps, attachment references, and `createdAt`. Require the project and author to exist and be authorized before insertion.

### `attachments`

Metadata only: attachment UUID, `resourceType` (`PROJECT`, `PATENT`, or `STARTUP`), `resourceId` UUID, optional `projectId`, uploader UUID, random `storageKey`, original filename, content type, file size, checksum, confidentiality level, and timestamps. File bytes live in the private filesystem, not either database. The service validates that the referenced resource exists in PostgreSQL and authorizes access before creating or serving metadata.

Use MongoDB schema validation for required types/ranges, explicit schema versions, and bounded report/document sizes. Do not embed unbounded report arrays into a single project document.

## Indexing strategy

PostgreSQL starting indexes (verify with representative data and `EXPLAIN ANALYZE`):

- Unique normalized email (`lower(email)`) and unique institutional codes.
- `projects(owner_id, created_at DESC)`.
- `projects(review_status, submitted_at DESC)` for the admin queue and `projects(faculty_id, review_status, created_at DESC)` for administrative filters.
- `project_members(user_id, project_id)` and unique `(project_id, user_id)`.
- `project_reviews(project_id, created_at DESC)` and corresponding patent/startup review history indexes.
- `project_status_history(project_id, changed_at DESC)`.
- `patents(review_status, filing_status, filing_date)` and `startups(review_status, legal_status, created_at)`.
- Use a GIN/full-text index only if selected search semantics justify it; keyword joins should have indexes on both foreign keys.

MongoDB:

- Unique index on `project_specs.projectId`.
- Compound `{ projectId: 1, createdAt: -1 }` for reports and `{ resourceType: 1, resourceId: 1, createdAt: -1 }` for attachments.
- Index status/date/domain filters only when those fields are intentionally canonical/queryable in PostgreSQL or are scoped Mongo-only attributes. Do not create duplicate canonical status fields just to index them.

## Metric definitions and authorization

All dashboard queries apply scope in the repository/service layer, not in browser filtering:

- **Active users:** count accounts not disabled. `USER` sees its own account only; `ADMIN` sees the institutional count and may export authorized account fields.
- **Inventors:** `COUNT(DISTINCT inventor_profiles.id)` for active profiles, deduplicated by user or external identity. Do not count project owners or every registered account.
- **Projects by status:** count non-deleted projects by current status. `USER` sees owned projects; `ADMIN` sees institution-wide results.
- **Pending reviews:** count projects in `SUBMITTED` or `UNDER_REVIEW`. A user sees their own pending submissions; an admin sees the institutional queue.
- **Patents by status:** count by legal `filing_status` (including filed/granted); review queue metrics separately use university `review_status`. **Startups by status:** report university `review_status` and legal status separately. Apply the same ownership/admin scope.
- **Monthly submissions:** count submission events by submission timestamp/month, not by record creation date.
- **Review outcomes:** count immutable status-history decisions by decision date. A user sees own outcomes; an admin sees all.
- **Exports:** users export only their own authorized records; admins export within institutional scope. Public unauthenticated access receives only the same approved summary projection as the directory and has no detailed CSV export.

An approved record is automatically present in the public directory. Public summaries are selected from a narrow SQL view/API projection: the distinct public-safe title, innovation type, domain/sector, faculty where applicable, and optional public abstract. Require that public-safe title before submission. Internal titles, full descriptions/objectives, technical specifications, reports, contact details, patent application data, and files remain private even after approval. Public endpoints must not read MongoDB specifications or report collections.

## Advanced database coursework deliverables

- Flyway migrations for schema creation and later changes; `ddl-auto=validate` or `none`, never production `update`.
- At least two useful SQL views, e.g. `v_project_counts_by_faculty_status` and `v_faculty_approved_project_rank`.
- Stored function for a meaningful allowed-transition or reporting operation; keep service validation and database constraints consistent.
- Two triggers, e.g. update `updated_at` and append a project status-history row. Avoid duplicate application-side history writes.
- Demonstrate joins, subqueries, `GROUP BY`, `HAVING`, aggregate `FILTER`, window ranking, and one analyzed query with `EXPLAIN ANALYZE`.
- Mongo validator(s), the indexes above, and aggregation pipelines demonstrating `$match`, `$unwind` where relevant, `$group`, `$project`, and `$sort`.
- Synthetic seed data only; never use real student or unpublished invention data in checked-in fixtures.

## Cross-database writes and recovery

Never use a distributed transaction across PostgreSQL and MongoDB. Commit canonical records and an outbox event in one PostgreSQL transaction. A retryable relay performs idempotent Mongo upserts keyed by `projectId` and event version, then marks the event processed. Retries must be observable, and exhausted failures must be surfaced for operator action.

If a user-facing operation requires the Mongo document before it can be considered complete, return a retryable failure/accepted state rather than a success-shaped response. Document the consistency window and repair command. No path should leave a Mongo document authoritative over a PostgreSQL status.

## Migration, backup, retention

- Version all PostgreSQL schema changes with Flyway; apply migrations once at startup/deployment under a controlled application account.
- Initialize Mongo validators/indexes through an idempotent setup runner; record applied setup versions in `schema_migrations`, and add a new versioned migration for each later schema change.
- Back up PostgreSQL, MongoDB, and private file storage with coordinated timestamps and access controls; encrypt backups and keep off-host copies where policy permits.
- Test restore into an isolated environment, including file metadata-to-bytes verification and outbox recovery.
- Define retention and deletion rules for accounts, confidential research, rejected submissions, attachments, security events, and audit records with the university before production.

## Remaining implementation configuration

- Exact institutional lists/codes, faculty and department hierarchy.
- Confirm whether patents/startups must always attach to a project.
- Confirm the canonical identity/deduplication rule for external inventor profiles.
- Confirm allowed file extensions; enforce a configurable 25 MiB maximum per file (the UI's current PDF/PNG/JPG list is the initial candidate).
- Confirm data retention and account deactivation rules.
- MongoDB operational version and storage/backup paths on Ubuntu.
- Configure SMTP host, port, TLS mode, sender, and credentials through deployment secrets; registration activation does not depend on email verification.

See [er-diagram.md](./er-diagram.md), [api-contract.md](../api/api-contract.md), and [authorization-matrix.md](../architecture/authorization-matrix.md) for the related Phase 1 artifacts.
