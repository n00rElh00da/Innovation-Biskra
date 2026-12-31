CREATE TABLE innovation_records (
    id UUID PRIMARY KEY,
    owner_id UUID NOT NULL REFERENCES user_accounts (id) ON DELETE RESTRICT,
    kind VARCHAR(16) NOT NULL,
    title VARCHAR(250) NOT NULL,
    reference_code VARCHAR(120) NOT NULL,
    business_status VARCHAR(80) NOT NULL,
    label VARCHAR(120),
    validation VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_innovation_records_kind CHECK (kind IN ('PATENT', 'STARTUP')),
    CONSTRAINT ck_innovation_records_validation CHECK (validation IN ('DRAFT', 'PENDING', 'APPROVED', 'REJECTED')),
    CONSTRAINT ck_innovation_records_title_not_blank CHECK (length(btrim(title)) > 0)
);

CREATE INDEX ix_innovation_records_owner_kind_created
    ON innovation_records (owner_id, kind, created_at DESC);
CREATE INDEX ix_innovation_records_kind_validation_created
    ON innovation_records (kind, validation, created_at DESC);

CREATE TABLE innovation_record_details (
    record_id UUID NOT NULL REFERENCES innovation_records (id) ON DELETE CASCADE,
    detail_key VARCHAR(80) NOT NULL,
    detail_value TEXT NOT NULL,
    CONSTRAINT pk_innovation_record_details PRIMARY KEY (record_id, detail_key)
);

CREATE TABLE innovation_record_files (
    record_id UUID NOT NULL REFERENCES innovation_records (id) ON DELETE CASCADE,
    position INTEGER NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_size BIGINT NOT NULL,
    CONSTRAINT pk_innovation_record_files PRIMARY KEY (record_id, position),
    CONSTRAINT ck_innovation_record_file_size CHECK (file_size BETWEEN 0 AND 26214400)
);

CREATE TABLE innovation_reviews (
    id UUID PRIMARY KEY,
    record_id UUID NOT NULL REFERENCES innovation_records (id) ON DELETE CASCADE,
    admin_id UUID NOT NULL REFERENCES user_accounts (id) ON DELETE RESTRICT,
    decision VARCHAR(16) NOT NULL,
    reason VARCHAR(1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_innovation_review_decision CHECK (decision IN ('Approved', 'Rejected')),
    CONSTRAINT ck_innovation_review_reason CHECK (decision <> 'Rejected' OR length(btrim(reason)) > 0)
);

CREATE INDEX ix_innovation_reviews_record_created ON innovation_reviews (record_id, created_at);
