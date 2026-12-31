CREATE TABLE projects (
    id UUID PRIMARY KEY,
    owner_id UUID NOT NULL REFERENCES user_accounts (id) ON DELETE RESTRICT,
    title VARCHAR(250) NOT NULL,
    description TEXT NOT NULL,
    objectives TEXT,
    domain VARCHAR(120) NOT NULL,
    faculty VARCHAR(150) NOT NULL,
    progress VARCHAR(32) NOT NULL,
    validation VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    project_type VARCHAR(60) NOT NULL,
    start_date DATE NOT NULL,
    keywords VARCHAR(500),
    supervisor VARCHAR(150),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_projects_validation CHECK (validation IN ('DRAFT', 'PENDING', 'APPROVED', 'REJECTED')),
    CONSTRAINT ck_projects_progress CHECK (progress IN ('Idea', 'Prototype', 'Pilot', 'Commercialisation')),
    CONSTRAINT ck_projects_title_not_blank CHECK (length(btrim(title)) > 0),
    CONSTRAINT ck_projects_description_not_blank CHECK (length(btrim(description)) > 0)
);

CREATE INDEX ix_projects_owner_created ON projects (owner_id, created_at DESC);
CREATE INDEX ix_projects_validation_created ON projects (validation, created_at DESC);
CREATE INDEX ix_projects_faculty ON projects (faculty);

CREATE TABLE project_team_members (
    project_id UUID NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    position INTEGER NOT NULL,
    member_name VARCHAR(120) NOT NULL,
    member_role VARCHAR(120) NOT NULL,
    CONSTRAINT pk_project_team_members PRIMARY KEY (project_id, position),
    CONSTRAINT ck_project_team_member_name_not_blank CHECK (length(btrim(member_name)) > 0),
    CONSTRAINT ck_project_team_member_role_not_blank CHECK (length(btrim(member_role)) > 0)
);

CREATE TABLE project_files (
    project_id UUID NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    position INTEGER NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_size BIGINT NOT NULL,
    CONSTRAINT pk_project_files PRIMARY KEY (project_id, position),
    CONSTRAINT ck_project_file_size CHECK (file_size BETWEEN 0 AND 26214400)
);

CREATE TABLE project_reviews (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    admin_id UUID NOT NULL REFERENCES user_accounts (id) ON DELETE RESTRICT,
    decision VARCHAR(16) NOT NULL,
    reason VARCHAR(1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_project_review_decision CHECK (decision IN ('Approved', 'Rejected')),
    CONSTRAINT ck_project_review_reason CHECK (decision <> 'Rejected' OR length(btrim(reason)) > 0)
);

CREATE INDEX ix_project_reviews_project_created ON project_reviews (project_id, created_at);
