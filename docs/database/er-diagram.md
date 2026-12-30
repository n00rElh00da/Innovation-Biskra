# Innovation Biskra - PostgreSQL ER Diagram

This diagram represents the proposed relational source of truth. MongoDB document references use the same UUIDs but are not relational foreign keys. Public reads use summary projections and do not expose full records.

```mermaid
erDiagram
    FACULTY ||--o{ DEPARTMENT : contains
    DEPARTMENT ||--o{ LABORATORY : contains
    DEPARTMENT ||--o{ USERS : affiliates
    LABORATORY o|--o{ USERS : affiliates
    USERS ||--o{ USER_ROLES : receives
    ROLES ||--o{ USER_ROLES : grants
    USERS ||--o| INVENTOR_PROFILES : may_have
    EXTERNAL_COLLABORATORS ||--o| INVENTOR_PROFILES : may_have

    USERS ||--o{ PROJECTS : owns
    PROJECTS ||--o{ PROJECT_MEMBERS : has
    USERS o|--o{ PROJECT_MEMBERS : registered_member
    EXTERNAL_COLLABORATORS o|--o{ PROJECT_MEMBERS : external_member
    PROJECTS ||--o{ PROJECT_KEYWORDS : tagged
    KEYWORDS ||--o{ PROJECT_KEYWORDS : used_by
    PROJECTS ||--o{ PROJECT_REVIEWS : reviewed
    USERS ||--o{ PROJECT_REVIEWS : admin_actor
    PROJECTS ||--o{ PROJECT_STATUS_HISTORY : changes

    PROJECTS o|--o{ PATENTS : relates_to
    PATENTS ||--o{ PATENT_REVIEWS : reviewed
    USERS ||--o{ PATENT_REVIEWS : admin_actor
    PATENTS ||--o{ PATENT_STATUS_HISTORY : changes
    PATENTS ||--o{ PATENT_INVENTORS : has
    INVENTOR_PROFILES ||--o{ PATENT_INVENTORS : identifies
    PROJECTS o|--o{ STARTUPS : relates_to
    STARTUPS ||--o{ STARTUP_REVIEWS : reviewed
    USERS ||--o{ STARTUP_REVIEWS : admin_actor
    STARTUPS ||--o{ STARTUP_STATUS_HISTORY : changes
    STARTUPS ||--o{ STARTUP_MEMBERS : has
    USERS o|--o{ STARTUP_MEMBERS : registered_member
    EXTERNAL_COLLABORATORS o|--o{ STARTUP_MEMBERS : external_member
    STARTUPS ||--o{ STARTUP_PRODUCTS : offers
    STARTUPS ||--o{ STARTUP_PARTNERS : partners
    STARTUPS ||--o{ STARTUP_LABELS : receives
    LABELS ||--o{ STARTUP_LABELS : awarded

    USERS ||--o{ AUDIT_LOGS : acts
    USERS ||--o{ PASSWORD_RESET_TOKENS : resets
    FACULTY {
        uuid id PK
        string code UK
        string name
        boolean is_active
        timestamp archived_at
    }
    DEPARTMENT {
        uuid id PK
        uuid faculty_id FK
        string code UK
        string name
        boolean is_active
        timestamp archived_at
    }
    LABORATORY {
        uuid id PK
        uuid department_id FK
        string code UK
        string name
        boolean is_active
        timestamp archived_at
    }
    USERS {
        uuid id PK
        uuid department_id FK
        uuid laboratory_id FK
        string email UK
        string password_hash
        string account_status
        string academic_status
    }
    ROLES {
        uuid id PK
        string name UK
    }
    USER_ROLES {
        uuid user_id PK, FK
        uuid role_id FK
    }
    INVENTOR_PROFILES {
        uuid id PK
        uuid user_id FK
        uuid external_collaborator_id FK
        string status
    }
    EXTERNAL_COLLABORATORS {
        uuid id PK
        string display_name
        string email
        string affiliation
    }
    PROJECTS {
        uuid id PK
        uuid owner_id FK
        uuid faculty_id FK
        uuid department_id FK
        string title
        string public_title
        string review_status
        string progress_stage
        string public_abstract
        timestamp submitted_at
        timestamp approved_at
    }
    PROJECT_MEMBERS {
        uuid id PK
        uuid project_id FK
        uuid user_id FK
        uuid external_collaborator_id FK
        string member_role
    }
    KEYWORDS {
        uuid id PK
        string normalized_value UK
    }
    PROJECT_KEYWORDS {
        uuid project_id PK, FK
        uuid keyword_id PK, FK
    }
    PROJECT_REVIEWS {
        uuid id PK
        uuid project_id FK
        uuid admin_id FK
        string decision
        string comment
        timestamp created_at
    }
    PROJECT_STATUS_HISTORY {
        uuid id PK
        uuid project_id FK
        uuid actor_id FK
        string old_status
        string new_status
        timestamp changed_at
    }
    PATENT_REVIEWS {
        uuid id PK
        uuid patent_id FK
        uuid admin_id FK
        string decision
        string comment
        timestamp created_at
    }
    PATENT_STATUS_HISTORY {
        uuid id PK
        uuid patent_id FK
        uuid actor_id FK
        string old_status
        string new_status
        timestamp changed_at
    }
    PATENTS {
        uuid id PK
        uuid project_id FK
        string title
        string public_title
        string application_number
        string review_status
        string filing_status
        string public_abstract
    }
    STARTUP_REVIEWS {
        uuid id PK
        uuid startup_id FK
        uuid admin_id FK
        string decision
        string comment
        timestamp created_at
    }
    STARTUP_STATUS_HISTORY {
        uuid id PK
        uuid startup_id FK
        uuid actor_id FK
        string old_status
        string new_status
        timestamp changed_at
    }
    PATENT_INVENTORS {
        uuid patent_id PK, FK
        uuid inventor_profile_id PK, FK
        int inventor_order
    }
    STARTUPS {
        uuid id PK
        uuid project_id FK
        string name
        string public_name
        string sector
        string legal_status
        string review_status
        string public_abstract
    }
    STARTUP_MEMBERS {
        uuid id PK
        uuid startup_id FK
        uuid user_id FK
        uuid external_collaborator_id FK
        string member_role
    }
    STARTUP_PRODUCTS {
        uuid id PK
        uuid startup_id FK
        string name
        string description
    }
    STARTUP_PARTNERS {
        uuid id PK
        uuid startup_id FK
        string name
        string description
    }
    LABELS {
        uuid id PK
        string name
        string issuer
    }
    STARTUP_LABELS {
        uuid startup_id PK, FK
        uuid label_id PK, FK
        date awarded_at
        string status
    }
    AUDIT_LOGS {
        uuid id PK
        uuid actor_id FK
        string action
        string entity_type
        uuid entity_id
        timestamp created_at
    }
    PASSWORD_RESET_TOKENS {
        uuid id PK
        uuid user_id FK
        string token_hash
        timestamp expires_at
        timestamp consumed_at
    }
    OUTBOX_EVENTS {
        uuid id PK
        string aggregate_type
        uuid aggregate_id
        string event_type
        timestamp processed_at
    }
```

## Constraints not fully expressed by the diagram

- `USERS.account_status` is `ACTIVE` at self-registration. `USER` is the only self-assignable role; public registration cannot assign `ADMIN`.
- The roles table contains only `USER` and `ADMIN`; add a unique constraint to `USER_ROLES.user_id` so an account has exactly one role. The first `ADMIN` is bootstrapped out of band.
- Admins maintain the faculty -> department -> laboratory catalog. `USERS` stores `department_id` and optional `laboratory_id`; faculty is derived through the department. Projects may store faculty and optional department attribution. Validate parent chains on writes.
- Catalog rows have active/archive state. Hard-delete only unreferenced rows; archive referenced rows and descendants, preserve foreign keys/history, and exclude archived rows from new selectors. Renames update labels everywhere through joins.
- Reparent referenced departments/laboratories only through an explicit audited reassignment; otherwise reject the move and preserve existing associations.
- `PROJECT_MEMBERS` and `STARTUP_MEMBERS` must reference exactly one of `user_id` and `external_collaborator_id` (check constraint). External collaborators have no account access.
- `INVENTOR_PROFILES` must reference one stable identity (a platform user or an external collaborator) and enforce deduplication.
- Project/patent/startup status transitions are checked in application services and recorded in append-only history. A database trigger updates timestamps and another records status changes.
- Approval automatically populates public listing eligibility, but public SQL views/API DTOs expose only allowlisted summaries. Full details and MongoDB documents remain private.
- MongoDB collections (`project_specs`, `progress_reports`, `attachments`) use resource IDs and user/profile UUIDs as application references only; there are no cross-database foreign keys.
