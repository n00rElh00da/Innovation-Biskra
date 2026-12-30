# Innovation Biskra - Frontend/Backend Gap Analysis

## Current frontend

The existing `frontend/` folder is a Next.js App Router application with strict TypeScript. Its App Router includes public home/directory pages; login and registration; project list/create/detail; inventor dashboard/profile; patents and startups; and admin dashboard, review queue, project filtering, and history. Shared components implement navigation, forms, charts, records, theme/language controls, and a 3D network hero.

`npm run build` passed in the audit. The installed development page emitted a deprecated `THREE.Clock` warning. No frontend test/lint scripts or E2E tests are configured.

## Feature-by-feature gaps

| Area | Existing UI/service | Backend contract or frontend adjustment |
|---|---|---|
| Authentication | Demo login/register; account and current user in browser storage. | `/auth/register`, `/auth/login`, `/auth/logout`, `/auth/me`; server session/CSRF. Activate new `USER` accounts immediately, show safe errors, restore session from `/me`, invalidate on logout/expiry, and remove demo accounts from production. Use configurable SMTP for password reset and notification email. |
| Profile | Academic fields and profile editor use local storage; faculty/department/laboratory are free-text inputs. | Authenticated `/users/me` DTO and update endpoint. Replace institution text fields with cascading selectors backed by active catalog APIs; server validates the selected parent chain. |
| Institution catalogs | No admin catalog-management screen or reference data service. | Add `/admin/institutions` for admin CRUD of faculties, departments, and laboratories. Users choose available values; renames resolve by stable ID everywhere; archived values disappear from new selections but remain visible on historical records. |
| Projects | Create/edit/list/progress/submit/review are modeled by local mock service; owner ID is supplied from UI and faculty is free text. | Persist SQL canonical project/member/keyword/history records; flexible Mongo spec/report; derive owner from principal. Replace faculty text with the active catalog selector (and optional dependent department), add a public-safe title/abstract separate from confidential title/description, validated transitions, server pagination and filter metadata. |
| Collaborators | Free-text member name and role. | Use project-member associations for registered users and a separate external-collaborator identity for people without accounts. External collaborators do not receive access to the platform. Enforce owner/admin permissions. |
| Documents | File picker filters filename extension/size but saves only names and sizes; current client limit is 5 MB. | Real multipart API and private file service; backend checks bytes/MIME/signature and authorized resource state; enforce a configurable 25 MiB per-file limit at frontend, API, and proxy; API streams authorized downloads. |
| Patents/startups | Generic local record service with kind-specific strings/details; review history is local. | Relational patent/startup tables and status histories; inventor/startup-member relationships; separate legal/review states, validated public-safe titles, server-side reviews, uploads, search and export. |
| Public directory | Public page shows approved projects and title/domain/faculty; client service may return full records. | Approval automatically publishes a public-safe title and allowlisted summary of projects, patents, and startups. Add a summary-only response DTO; keep internal titles/descriptions, technical data, reports, personal contact details, patent application details, and attachments private after approval. |
| Admin/reviews | Client role guard; review actions accept admin ID from the client; users cannot be managed. | Use only `USER` and `ADMIN` roles. Derive reviewer/admin from principal; audit immutable decisions. Add admin account-management route and make admin authority server-side. |
| Analytics | Charts/counts in browser; inventor count is distinct project owners; source is mock list. | Define metrics in the requirements analysis and implement PostgreSQL aggregate queries/views. `USER` sees own metrics; `ADMIN` sees institutional metrics. Count distinct active inventor profiles, not project owners or all accounts. |
| Search/CSV | Admin filtering and CSV are client-side and limited to currently loaded data. | Server-side filters/sorting/pagination. CSV endpoint enforces role/scope and same filters, selects authorized columns, escapes CSV and formula-leading cells. |
| Localization/accessibility | FR/EN/AR switch and `dir=rtl` exist, but many screen strings remain hard-coded. | Move all user-visible strings to translations; test RTL, focus/keyboard, chart alternatives, form errors and responsive admin workflows. |
| Configuration | `NEXT_PUBLIC_DATA_MODE=mock` is the example/default mode. Services have `/api` adapters for some resources only. | Production build requires API mode and must not silently fall back to mock. Keep secret values out of `NEXT_PUBLIC_`. Use a typed API client and explicit response/error DTOs. Deploy through portable Docker Compose on a Docker-compatible host; keep Ubuntu 24.04/systemd as the course demonstration target. |

## Frontend API contract adjustments

1. Use `/api/v1` via the same-origin Nginx path. Browser requests include session cookies and CSRF token for mutations.
2. Replace `auth.login()`/`register()` with async requests and model `GET /auth/me` as the source of session state.
3. Remove `ownerId`, `adminId`, and role from authorization-sensitive request bodies; backend derives actor from principal.
4. Use explicit transport DTOs and pagination (`content`, page number, page size, total elements/pages). The current `toList()` unwraps only an array or the first Spring `content` page and loses the rest of pagination state.
5. Centralize API errors, including validation field errors, unauthorized/forbidden, conflict (invalid transition), not found, and service unavailable. Keep visible loading, empty, retry, and error states.
6. Replace fake files with upload/download operations and show progress/failure. Show file access only when the backend authorizes it.
7. Publish approved resources automatically through a summary-only public projection using a distinct public-safe title; never return confidential record details just because status is `Approved`.
8. Keep mock implementations only in development/test fixtures, selected explicitly, and never compiled as the production default.

## Acceptance test map

- Registration -> login -> `/me` -> refresh/session restoration -> logout -> protected API returns unauthenticated.
- Admin adds/renames/archives a faculty, department, or laboratory; dependent selectors update, invalid parent combinations fail server-side, and old profile/project references remain intact.
- Owner creates draft, edits it, adds permitted members/spec, submits, and sees a recorded decision; invalid state transitions fail.
- Another user cannot read/edit the project by changing its UUID; admin access is limited by role and scope.
- Public directory lists only approved projects, patents, and startups using an allowlisted summary; full/confidential data and attachments remain private after approval.
- Upload rejects files above 25 MiB, disallowed/spoofed content, and unauthorized attempts; authorized download works and is audited.
- `ADMIN` can review records, reject/request changes only with reason, and cannot overwrite prior decisions silently; `USER` and `ADMIN` are the only application roles.
- Dashboard values come from backend metrics and include active inventors independently of project ownership.
- Search pagination/filters and CSV export stay consistent; export excludes private fields and formula payloads.
- Playwright covers mobile layout, translation/RTL, loading/error/empty states, session expiration, and end-to-end user/admin flows.

## Risks and sequencing

Implement authentication and resource authorization before wiring write-capable pages. Introduce API DTOs without leaking persistence models. Add visibility before enabling any public backend endpoint. Build upload security before linking visible upload buttons to production. Migrate one workflow at a time and retain the existing look and reusable components.
