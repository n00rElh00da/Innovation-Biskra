# Innovation Biskra - Authorization Matrix

## Actors

There are two authenticated application roles only:

- `USER`: immediately active after successful self-registration. Academic status (student, doctoral candidate, researcher, etc.) is profile data, not an application role.
- `ADMIN`: all `USER` capabilities plus account management, review, institution-wide analytics, and authorized exports.

An unauthenticated public visitor is not an application role. It can access only the public innovation summary endpoints. External collaborators may be recorded on a project without accounts; they receive no login or API access.

The backend is authoritative. Frontend route guards and hidden buttons are UX aids only.

## Resource rules

| Resource/action | Public visitor | USER | ADMIN |
|---|---|---|---|
| Register/login/reset password | Allowed | Allowed | Allowed |
| Read own profile | No | Own profile | Any profile for authorized administration |
| Update profile | No | Own profile; role/account status cannot be changed | Any profile, with audit |
| Read institution catalog | Active options needed for registration | Active options for profile/project forms | Active and archived catalog |
| Create/update/archive faculties, departments, laboratories | No | No | Yes; parent-child rules enforced and every change audited |
| Read/create/edit project draft | Public summary only | Own projects; edit only in allowed states | Institution-wide; edit only through explicit admin workflow |
| Submit project | No | Own project | On behalf of a user only through an audited admin workflow |
| Review/approve/reject/request revision | No | No | Any eligible submission; required comment for rejection/revision |
| Manage project collaborators | No | Own projects; registered or external collaborators | Any project |
| Read technical specification, report, full description, or attachment | No | Own project only | Administrative access, logged |
| Read project/patent/startup public listing | Approved summary only | Approved summary plus own full records | Approved summary plus authorized full records |
| Create/edit patents and startups | No | Own records and permitted states | Institution-wide, audited |
| View/export personal project metrics | No | Own records only | Own records and institution-wide |
| View/export institution-wide analytics | No | No | Yes |
| Export data | No detailed CSV | Own authorized records only | Authorized institutional scope; excludes fields not permitted for export |
| Manage accounts/status | No | No | Yes, except cannot disable/demote the last active admin |
| Assign `ADMIN` role | No | No | Yes, audited; cannot elevate self through ordinary profile APIs |
| Access MongoDB/PostgreSQL directly | No | No | No; backend service accounts only |

## Enforcement requirements

For every request, the backend must check authentication, role, object ownership, allowed lifecycle state, and field/resource confidentiality. Apply checks in the service layer as well as endpoint configuration where appropriate. Use repository queries scoped to the principal (for example, `findByIdAndOwnerId`) rather than fetching unrestricted data and relying on client filtering.

Use a non-disclosing not-found response for resources the caller is not allowed to discover where that is appropriate. Never accept `ownerId`, `adminId`, `userRole`, or institution scope from a request as proof of authority.

Admin-role assignment is restricted to authenticated admins and recorded in the audit log. Bootstrap the first admin outside public registration. Reject removal/demotion of the last active admin and prevent a user from assigning a role through profile updates.

Catalog `DELETE` is not an unrestricted cascade. Unreferenced entries may be physically deleted. Referenced entries are archived, removed from new-user selections, and retained for existing profiles/projects and historical reporting. Archiving a faculty or department archives its active descendants in the same transaction.

## Public publication policy

Approval automatically publishes an allowlisted summary of projects, patents, and startups. The summary is available to unauthenticated visitors. A distinct public-safe title is required before submission, and an optional abstract must be written for public disclosure. Full/internal titles, full record DTOs, and files are never serialized by public endpoints.

Public projection excludes full descriptions/objectives, MongoDB specifications/reports, collaborator names/contact details, user email/phone, patent application numbers and private filing data, startup private business details, and all attachments. Public search, filtering, counts, and exports must use the same approved-summary scope. No public detailed CSV endpoint is provided.

## Metric and export scope

- `USER` analytics and exports are restricted to owned records and the user's own inventor profile.
- `ADMIN` analytics and exports are institution-wide, subject to field-level export restrictions.
- Public visitor access is limited to approved summary listings; do not expose institutional aggregate dashboards by default.
- Counts must be computed by database queries using the same scope as the underlying list. Inventor totals count distinct active inventor profiles, never project owners.
