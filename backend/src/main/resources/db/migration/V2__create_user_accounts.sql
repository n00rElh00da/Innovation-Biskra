CREATE TABLE user_accounts (
    id UUID PRIMARY KEY,
    email VARCHAR(254) NOT NULL,
    display_name VARCHAR(120) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(16) NOT NULL DEFAULT 'USER',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_user_accounts_email_normalized CHECK (email = lower(email)),
    CONSTRAINT ck_user_accounts_display_name_not_blank CHECK (length(btrim(display_name)) > 0),
    CONSTRAINT ck_user_accounts_role CHECK (role IN ('USER', 'ADMIN'))
);

CREATE UNIQUE INDEX uq_user_accounts_email ON user_accounts (email);
