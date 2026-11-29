CREATE TABLE municipalities (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(40) NOT NULL,
    name VARCHAR(120) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_municipalities_code UNIQUE (code)
) ENGINE=InnoDB;

CREATE TABLE wards (
    id BIGINT NOT NULL AUTO_INCREMENT,
    municipality_id BIGINT NOT NULL,
    code VARCHAR(40) NOT NULL,
    name VARCHAR(120) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_wards_municipality_code UNIQUE (municipality_id, code),
    CONSTRAINT uk_wards_id_municipality UNIQUE (id, municipality_id),
    CONSTRAINT fk_wards_municipality FOREIGN KEY (municipality_id)
        REFERENCES municipalities (id)
) ENGINE=InnoDB;

CREATE TABLE cc_users (
    id CHAR(36) NOT NULL,
    email VARCHAR(254) NOT NULL,
    email_normalized VARCHAR(254) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    display_name VARCHAR(120) NOT NULL,
    role VARCHAR(32) NOT NULL,
    account_status VARCHAR(32) NOT NULL,
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    municipality_id BIGINT NULL,
    ward_id BIGINT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_cc_users_email_normalized UNIQUE (email_normalized),
    CONSTRAINT fk_cc_users_municipality FOREIGN KEY (municipality_id)
        REFERENCES municipalities (id),
    CONSTRAINT fk_cc_users_ward_municipality FOREIGN KEY (ward_id, municipality_id)
        REFERENCES wards (id, municipality_id),
    CONSTRAINT chk_cc_users_role CHECK (role IN (
        'CITIZEN', 'WORKER', 'WARD_OFFICER', 'CITY_ADMIN', 'CENTER_OPERATOR', 'SUPER_ADMIN'
    )),
    CONSTRAINT chk_cc_users_account_status CHECK (account_status IN (
        'PENDING_VERIFICATION', 'PENDING_APPROVAL', 'ACTIVE', 'SUSPENDED', 'DELETED'
    )),
    INDEX ix_cc_users_municipality_role (municipality_id, role),
    INDEX ix_cc_users_ward_role (municipality_id, ward_id, role)
) ENGINE=InnoDB;
