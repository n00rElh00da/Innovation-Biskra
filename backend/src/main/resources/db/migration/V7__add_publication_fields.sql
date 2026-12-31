ALTER TABLE projects
    ADD COLUMN public_title VARCHAR(250),
    ADD COLUMN public_abstract TEXT;

ALTER TABLE innovation_records
    ADD COLUMN public_title VARCHAR(250),
    ADD COLUMN public_abstract TEXT;

ALTER TABLE projects
    ADD CONSTRAINT ck_projects_public_title_not_blank
        CHECK (public_title IS NULL OR length(btrim(public_title)) > 0);

ALTER TABLE innovation_records
    ADD CONSTRAINT ck_innovation_records_public_title_not_blank
        CHECK (public_title IS NULL OR length(btrim(public_title)) > 0);

CREATE INDEX ix_projects_public_listing
    ON projects (updated_at DESC, id)
    WHERE validation = 'APPROVED' AND public_title IS NOT NULL;

CREATE INDEX ix_innovation_records_public_listing
    ON innovation_records (kind, updated_at DESC, id)
    WHERE validation = 'APPROVED' AND public_title IS NOT NULL;
