ALTER TABLE cc_users
    ADD CONSTRAINT uk_cc_users_id_municipality UNIQUE (id, municipality_id);

CREATE TABLE addresses (
    id CHAR(36) NOT NULL,
    user_id CHAR(36) NOT NULL,
    municipality_id BIGINT NOT NULL,
    ward_id BIGINT NOT NULL,
    label VARCHAR(80) NOT NULL,
    address_line VARCHAR(500) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_addresses_user_municipality FOREIGN KEY (user_id, municipality_id)
        REFERENCES cc_users (id, municipality_id) ON DELETE CASCADE,
    CONSTRAINT fk_addresses_ward_municipality FOREIGN KEY (ward_id, municipality_id)
        REFERENCES wards (id, municipality_id),
    INDEX ix_addresses_user_created (user_id, created_at),
    INDEX ix_addresses_municipality_ward (municipality_id, ward_id)
) ENGINE=InnoDB;
