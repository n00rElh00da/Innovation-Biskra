CREATE TABLE faculties (
    id UUID PRIMARY KEY,
    code VARCHAR(32) NOT NULL,
    name VARCHAR(150) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    archived_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_faculties_code_not_blank CHECK (length(btrim(code)) > 0),
    CONSTRAINT ck_faculties_name_not_blank CHECK (length(btrim(name)) > 0)
);

CREATE UNIQUE INDEX uq_faculties_active_code
    ON faculties (lower(code))
    WHERE archived_at IS NULL;

CREATE UNIQUE INDEX uq_faculties_active_name
    ON faculties (lower(name))
    WHERE archived_at IS NULL;

CREATE TABLE departments (
    id UUID PRIMARY KEY,
    faculty_id UUID NOT NULL REFERENCES faculties (id) ON DELETE RESTRICT,
    code VARCHAR(32) NOT NULL,
    name VARCHAR(150) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    archived_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_departments_code_not_blank CHECK (length(btrim(code)) > 0),
    CONSTRAINT ck_departments_name_not_blank CHECK (length(btrim(name)) > 0)
);

CREATE UNIQUE INDEX uq_departments_active_faculty_code
    ON departments (faculty_id, lower(code))
    WHERE archived_at IS NULL;

CREATE UNIQUE INDEX uq_departments_active_faculty_name
    ON departments (faculty_id, lower(name))
    WHERE archived_at IS NULL;

CREATE INDEX ix_departments_faculty_id ON departments (faculty_id);

CREATE TABLE laboratories (
    id UUID PRIMARY KEY,
    department_id UUID NOT NULL REFERENCES departments (id) ON DELETE RESTRICT,
    code VARCHAR(32) NOT NULL,
    name VARCHAR(150) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    archived_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_laboratories_code_not_blank CHECK (length(btrim(code)) > 0),
    CONSTRAINT ck_laboratories_name_not_blank CHECK (length(btrim(name)) > 0)
);

CREATE UNIQUE INDEX uq_laboratories_active_department_code
    ON laboratories (department_id, lower(code))
    WHERE archived_at IS NULL;

CREATE UNIQUE INDEX uq_laboratories_active_department_name
    ON laboratories (department_id, lower(name))
    WHERE archived_at IS NULL;

CREATE INDEX ix_laboratories_department_id ON laboratories (department_id);

CREATE FUNCTION update_updated_at()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_faculties_updated_at
    BEFORE UPDATE ON faculties
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at();

CREATE TRIGGER trg_departments_updated_at
    BEFORE UPDATE ON departments
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at();

CREATE TRIGGER trg_laboratories_updated_at
    BEFORE UPDATE ON laboratories
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at();
