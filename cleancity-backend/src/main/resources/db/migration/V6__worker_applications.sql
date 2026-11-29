CREATE TABLE worker_applications (
    id CHAR(36) NOT NULL,
    user_id CHAR(36) NOT NULL,
    municipality_id BIGINT NOT NULL,
    ward_id BIGINT NOT NULL,
    reference VARCHAR(1000) NOT NULL,
    status VARCHAR(32) NOT NULL,
    review_reason VARCHAR(1000) NULL,
    reviewed_by CHAR(36) NULL,
    reviewed_at TIMESTAMP(6) NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_worker_applications_user UNIQUE (user_id),
    CONSTRAINT fk_worker_applications_user_scope FOREIGN KEY (user_id, municipality_id)
        REFERENCES cc_users (id, municipality_id),
    CONSTRAINT fk_worker_applications_ward_scope FOREIGN KEY (ward_id, municipality_id)
        REFERENCES wards (id, municipality_id),
    CONSTRAINT fk_worker_applications_reviewer FOREIGN KEY (reviewed_by)
        REFERENCES cc_users (id),
    CONSTRAINT chk_worker_applications_status CHECK (status IN (
        'PENDING_VERIFICATION', 'PENDING', 'NEEDS_INFO', 'ACTIVE', 'REJECTED'
    )),
    INDEX ix_worker_applications_review_queue (
        municipality_id, ward_id, status, created_at
    )
) ENGINE=InnoDB;

CREATE TABLE worker_application_events (
    id CHAR(36) NOT NULL,
    application_id CHAR(36) NOT NULL,
    actor_user_id CHAR(36) NOT NULL,
    event_type VARCHAR(32) NOT NULL,
    previous_status VARCHAR(32) NULL,
    new_status VARCHAR(32) NOT NULL,
    reason VARCHAR(1000) NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_worker_application_events_application FOREIGN KEY (application_id)
        REFERENCES worker_applications (id),
    CONSTRAINT fk_worker_application_events_actor FOREIGN KEY (actor_user_id)
        REFERENCES cc_users (id),
    CONSTRAINT chk_worker_application_events_type CHECK (event_type IN (
        'SUBMITTED', 'EMAIL_VERIFIED', 'RESUBMITTED', 'APPROVED', 'REJECTED', 'INFORMATION_REQUESTED'
    )),
    INDEX ix_worker_application_events_order (application_id, created_at, id)
) ENGINE=InnoDB;
