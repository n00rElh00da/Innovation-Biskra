ALTER TABLE user_accounts
    ADD COLUMN first_name VARCHAR(60),
    ADD COLUMN last_name VARCHAR(60),
    ADD COLUMN phone VARCHAR(40),
    ADD COLUMN status VARCHAR(80),
    ADD COLUMN level VARCHAR(120),
    ADD COLUMN faculty VARCHAR(150),
    ADD COLUMN department VARCHAR(150),
    ADD COLUMN speciality VARCHAR(150),
    ADD COLUMN laboratory VARCHAR(150);
