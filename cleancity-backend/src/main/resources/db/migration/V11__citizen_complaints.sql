CREATE TABLE complaints (
    id CHAR(36) NOT NULL,
    user_id CHAR(36) NOT NULL,
    municipality_id BIGINT NOT NULL,
    ward_id BIGINT NOT NULL,
    category VARCHAR(60) NOT NULL,
    location VARCHAR(500) NOT NULL,
    description VARCHAR(2000) NOT NULL,
    severity VARCHAR(16) NOT NULL,
    latitude DECIMAL(9,6) NULL,
    longitude DECIMAL(9,6) NULL,
    status VARCHAR(32) NOT NULL,
    upvote_count INT NOT NULL DEFAULT 0,
    reminder_count INT NOT NULL DEFAULT 0,
    reminder_at TIMESTAMP(6) NULL,
    rating INT NULL,
    rating_comment VARCHAR(500) NULL,
    resolved_at TIMESTAMP(6) NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_complaint_user FOREIGN KEY (user_id) REFERENCES cc_users(id),
    CONSTRAINT fk_complaint_municipality FOREIGN KEY (municipality_id) REFERENCES municipalities(id),
    CONSTRAINT fk_complaint_ward FOREIGN KEY (ward_id) REFERENCES wards(id),
    INDEX ix_complaint_owner_status (user_id, status),
    INDEX ix_complaint_nearby (municipality_id, ward_id, status, latitude, longitude)
) ENGINE=InnoDB;

CREATE TABLE complaint_upvotes (
    complaint_id CHAR(36) NOT NULL,
    user_id CHAR(36) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (complaint_id, user_id),
    CONSTRAINT fk_complaint_upvote_complaint FOREIGN KEY (complaint_id) REFERENCES complaints(id),
    CONSTRAINT fk_complaint_upvote_user FOREIGN KEY (user_id) REFERENCES cc_users(id)
) ENGINE=InnoDB;
