ALTER TABLE cc_users
    ADD COLUMN phone_number VARCHAR(10) NULL AFTER display_name,
    ADD CONSTRAINT chk_cc_users_phone_number CHECK (
        phone_number IS NULL OR phone_number REGEXP '^[0-9]{10}$'
    );
