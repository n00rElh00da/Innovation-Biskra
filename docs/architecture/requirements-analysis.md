# Innovation Biskra - Phase 0 Requirements Analysis

## Scope and source material

This audit is limited to Phase 0, as requested in the implementation brief. It inspects the existing Next.js frontend and the supplied Advanced Databases mini-project specification. No backend, schema, or deployment implementation is included in this phase.

The academic specification requires a local university platform for inventor and project registration, project validation, patents, startups/labels, institutional statistics, PostgreSQL and MongoDB, and local deployment behind Nginx. Its security requirements include hashed passwords, server-side authorization, private unpublished inventions, file limits, secret management, and database isolation.

## Repository snapshot

- The workspace has a `frontend/` application, but no existing backend, database scripts, Docker Compose deployment, Nginx configuration, or systemd units were found.
- The frontend is a Next.js App Router application using React and strict TypeScript. Its source has 36 TypeScript/TSX/CSS files across App Router pages, components, service abstractions, i18n, and types.
- Implemented routes cover registration/login, projects and project details, patents, startups, profile, inventor dashboard, public directory, admin dashboard, review queue, project filters, and history.
- `npm run build` completed successfully during the audit. The package manifest currently defines `dev`, `build`, and `start`, but no dedicated test or lint scripts.
- The frontend README documents known integration limitations: auth/profile are still mocked in API mode, documents are not uploaded, statistics are calculated in the browser, and route guards are client-side.
- The workspace is not currently a Git repository, so there is no repository history or branch workflow to audit.

## Existing strengths

- A cohesive visual identity, responsive shell, dark theme, and French/English/Arabic language switch are already present.
- Project declaration, progress tracking, review decisions, rejection reasons, patent/startup forms, dashboard charts, filters, directory search, and CSV export have UI implementations.
- Project and record access are abstracted behind service interfaces, giving a starting point for replacing the local mock implementation.
- Forms include basic browser validation; rejected records require a reason in the review UI.
- CSV output quotes values and prefixes spreadsheet-formula-leading characters.

## Critical gaps and risks

| Priority | Finding | Impact / required response |
|---|---|---|
| Critical | `services/auth.ts` stores demo accounts and registered plaintext passwords in `localStorage`; login and roles are client-side. | Replace with Spring Security authentication. Never accept frontend identity, owner ID, or role as authority. |
| Critical | `services/projects.ts` and `services/records.ts` select seeded `localStorage` mock services unless `NEXT_PUBLIC_DATA_MODE=api`. | Keep fixtures only in isolated development/test mode. Production must fail clearly if API configuration is missing rather than silently using mock data. |
| Critical | `components/ui.tsx` checks the current user and role in the browser. | This is only a UX guard. Enforce authentication, role, ownership, institution, status, and confidentiality on every API request. |
| Critical | `app/innovation/page.tsx` is a public route and displays approved project fields without a backend-enforced public projection. | Publish approved records automatically, but expose only an allowlisted public summary. Keep full descriptions, reports, member contact information, technical specs, and documents private after approval. |
| High | File inputs retain only a client-side name and size; file bytes are discarded. | Implement a private storage service, authenticated upload/download, server-side validation, metadata, and access auditing. |
| High | Project, patent, and startup data plus statistics are primarily calculated in browser code over mock data. | Move persistence, filtering, pagination, CSV authorization, and metric definitions to backend services and database queries. |
| High | Client requests can include `ownerId` and `adminId`, and `toList()` discards Spring page metadata. | Derive actor/owner/reviewer from the authenticated principal. Define a paginated API DTO and update clients to use its content and page metadata. |
| High | Admin user/account management is not present in the current UI. | Add admin account management with server-side restrictions and audit logging. |
| High | Patent/startup/project UI data is a simplified prototype; collaborators are free-text names, and project lifecycle lacks revision requests. | Align forms and state transitions with domain rules; support both registered and external collaborators. |
| Medium | French/English/Arabic translations cover selected labels, while several forms, admin screens, and error messages are hard-coded in English. | Centralize visible strings and validate right-to-left layout and terminology before release. |
| Medium | The service adapter and `toList()` accept only arrays or the first Spring `content` page. | Agree a stable API contract including page metadata, validation errors, and filtering semantics. |
| Medium | No backend integration, E2E, unit, or accessibility test suite is present. | Add tests by phase; explicitly exercise security boundaries rather than treating UI hiding as authorization. |

## Current frontend data and business model

The TypeScript model includes a user role of `inventor` or `admin`; project validation states `Draft`, `Pending`, `Approved`, and `Rejected`; development stages; project fields, team names, file metadata, and decision history. Patents and startups use a generic record model with kind-specific fields stored in a string map.

The mock project and record services seed records and persist edits in browser storage. The admin dashboard derives counts and charts from those records. The current inventor statistic is the number of distinct project owners, not the number of active inventor accounts, so it does not meet the institutional definition of an inventor count.

The new backend should define canonical domain values and DTOs first. A small frontend adapter may translate API values to existing labels, but must not invent database state or treat `Pending` as a replacement for an explicitly modeled review state.

## Confirmed decisions

| Topic | Decision and design consequence |
|---|---|
| Actors | Only `USER` and `ADMIN` are application roles. Student, doctoral, researcher, faculty, and department details are profile/institution data, not separate permission roles. Public visitors can read only the approved public summaries. |
| Registration | Self-registration creates an active `USER` account immediately. Project review is separate from account activation. Registration cannot set the `ADMIN` role. |
| Publication | Approval automatically publishes the record's public summary. It does not publish confidential details. Public routes return an allowlisted summary only; use a separate public-safe title (and optional abstract) rather than exposing the private working title. Full descriptions, technical specifications, reports, member contact details, and attachments stay protected. |
| External collaborators | A project may include collaborators without platform accounts. Store their identity separately from users, expose no contact details publicly, and do not grant them access to the platform. |
| Upload limit | Set a configurable maximum of 25 MiB per uploaded file. Retain a server-enforced allowlist and validate actual content; the existing PDF/PNG/JPG list is the initial default pending final course/institution confirmation. |
| Email | An email provider is available. Integrate through configurable SMTP settings for password reset and notifications. Registration remains active immediately and does not wait for email verification. |
| Institution catalogs | Only `ADMIN` creates, renames, archives, or deletes faculties, departments, and laboratories from the admin catalog screen. Users choose active values from dependent selectors (faculty -> department -> optional laboratory), never type catalog names. Profile and project forms use the same catalog wherever they collect these affiliations. Records store stable foreign keys; displays and filters resolve current catalog names, so admin changes are reflected everywhere. Referenced entries are archived, not cascade-deleted; unused entries may be permanently deleted. |
| Actors, metrics, exports | `USER` sees/exports only their own authorized records and personal metrics. `ADMIN` sees institutional metrics and exports records within administrative scope. The implementation will not add separate faculty-admin or reviewer roles. |
| Deployment portability | Docker Compose is the primary deployment interface, with configurable domains, ports, secrets, and persistent storage rather than fixed host paths. Ubuntu 24.04 remains the academic reference target; systemd manages Compose there. A host must support Docker Engine/Compose (natively or through a Linux VM); no single application can literally run on every arbitrary host. |
| Initial catalog | Do not seed or hard-code faculty/department/laboratory names. After the first admin is bootstrapped, that admin creates the institution catalog before public registration is enabled. |

## Metric definitions and access

| Metric | Definition | USER | ADMIN | Export |
|---|---|---|---|---|
| Active users | Count of non-disabled platform accounts. | Own account only. | Institution-wide. | Admin-only institutional list; users cannot export other accounts. |
| Inventors | Count distinct active inventor profiles, deduplicated by platform user or external inventor identity. Not project owners. | Own profile/own records. | Institution-wide. | Only fields authorized for the exporter's scope. |
| Projects by status | Non-deleted project records grouped by current workflow status. | Own projects. | Institution-wide. | Own projects or admin-authorized filtered set. |
| Pending reviews | Project, patent, and startup submissions in `SUBMITTED` or `UNDER_REVIEW` awaiting an admin decision. | Own submissions. | Institution-wide queue. | Same scope as visible queue. |
| Patents by status | Count by legal filing state (`IN_PREPARATION`, `FILED`, `UNDER_EVALUATION`, `GRANTED`); university review state is reported separately. | Own records. | Institution-wide. | Same scope as visible records; filing details remain protected. |
| Startups by status | Report university review state separately from legal status. | Own records. | Institution-wide. | Same scope as visible records; confidential business fields remain protected. |
| Monthly submissions | Count by submission timestamp and month, not creation date. | Own submissions. | Institution-wide. | Same scope as visible data. |
| Review outcomes/trends | Count status-history decision events by decision date. | Own submission outcomes. | Institution-wide. | Same scope as visible data. |

Public, unauthenticated views expose approved summary records, not personal or confidential dashboard data. Use database queries with the same ownership/scope filters as the corresponding list endpoints.

## Proposed implementation order

1. Review and approve the Phase 1 architecture, data ownership, ER diagram, API contract, role matrix, and state machine.
2. Build the Java 21 / Spring Boot modular monolith foundation, PostgreSQL migrations, MongoDB validation/indexes, configuration profiles, health checks, error model, and API documentation.
3. Implement authentication, session/CSRF handling, role and resource authorization, and security tests before business endpoints.
4. Implement institutional data, profiles, projects, membership, submission/review history, then patents, startups, files, analytics, search, and export.
5. Replace the frontend mock adapters with API clients, update data types and forms, add public-summary presentation and real uploads, and implement pagination/session-aware error states.
6. Add PostgreSQL/MongoDB integration tests, API security tests, and Playwright workflows.
7. Add Docker images/Compose, Nginx, Ubuntu/systemd configuration, backup/restore, and verify a clean local deployment.

Each phase should have acceptance tests and stop criteria. Do not report later phases complete until their tests and local verification succeed.

## Remaining implementation configuration

- SMTP provider hostname/port/TLS mode and credentials must be supplied through deployment secrets; never commit them.
- Confirm the allowed file types with the instructor. The first implementation can retain PDF/PNG/JPG and enforce 25 MiB per file.
- Confirm the public-summary fields with the institution. The proposed safe default is public title, type, domain, faculty, and an optional specifically authored public abstract; do not expose internal titles, full descriptions, or attachments.
- Confirm whether startup/patent records must always link to a project.
- Confirm MongoDB version and target host storage/backup locations. Keep both configurable.
- Agree a backup retention duration and a production domain/TLS certificate method before production deployment.
- Provide SMTP provider settings through a protected deployment secret/configuration channel.

## Audit references

- Frontend overview and known limitations: [frontend/README.md](../../frontend/README.md)
- Routes and UI: [frontend/src/app](../../frontend/src/app), [frontend/src/components](../../frontend/src/components)
- API/mock adapters and domain types: [frontend/src/services](../../frontend/src/services), [frontend/src/types/index.ts](../../frontend/src/types/index.ts)
- Local configuration: [frontend/.env.example](../../frontend/.env.example), [frontend/package.json](../../frontend/package.json)
- Phase 1 API and access rules: [api-contract.md](../api/api-contract.md), [authorization-matrix.md](./authorization-matrix.md)
- Phase 1 data model: [er-diagram.md](../database/er-diagram.md), [data-ownership.md](../database/data-ownership.md)
