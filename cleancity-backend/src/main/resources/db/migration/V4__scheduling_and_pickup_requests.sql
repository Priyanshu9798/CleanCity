ALTER TABLE addresses
    ADD CONSTRAINT uk_addresses_owner_scope
        UNIQUE (id, user_id, municipality_id, ward_id);


CREATE TABLE slot_capacities (
    municipality_id BIGINT NOT NULL,
    ward_id BIGINT NOT NULL,
    collection_date DATE NOT NULL,
    slot_code VARCHAR(24) NOT NULL,
    max_capacity INT NOT NULL,
    reserved_count INT NOT NULL DEFAULT 0,
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (municipality_id, ward_id, collection_date, slot_code),
    CONSTRAINT fk_slot_capacities_ward FOREIGN KEY (ward_id, municipality_id)
        REFERENCES wards (id, municipality_id),
    CONSTRAINT chk_slot_capacities_code CHECK (slot_code IN ('MORNING', 'AFTERNOON', 'EVENING')),
    CONSTRAINT chk_slot_capacities_values CHECK (
        max_capacity BETWEEN 0 AND 10000
        AND reserved_count BETWEEN 0 AND max_capacity
    )
) ENGINE=InnoDB;


CREATE TABLE pickup_requests (
    id CHAR(36) NOT NULL,
    user_id CHAR(36) NOT NULL,
    municipality_id BIGINT NOT NULL,
    ward_id BIGINT NOT NULL,
    address_id CHAR(36) NOT NULL,
    collection_date DATE NOT NULL,
    slot_code VARCHAR(24) NOT NULL,
    category VARCHAR(60) NOT NULL,
    notes VARCHAR(1000) NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    idempotency_key VARCHAR(100) NOT NULL,
    active_address_guard TINYINT GENERATED ALWAYS AS (
        CASE WHEN status IN ('COLLECTED', 'CANCELLED', 'FAILED') THEN NULL ELSE 1 END
    ) STORED,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_pickup_idempotency UNIQUE (user_id, idempotency_key),
    CONSTRAINT uk_pickup_active_address_date UNIQUE (
        user_id, address_id, collection_date, active_address_guard
    ),
    CONSTRAINT fk_pickup_user_municipality FOREIGN KEY (user_id, municipality_id)
        REFERENCES cc_users (id, municipality_id),
    CONSTRAINT fk_pickup_ward_municipality FOREIGN KEY (ward_id, municipality_id)
        REFERENCES wards (id, municipality_id),
    CONSTRAINT fk_pickup_owned_address FOREIGN KEY (
        address_id, user_id, municipality_id, ward_id
    ) REFERENCES addresses (id, user_id, municipality_id, ward_id),
    CONSTRAINT fk_pickup_slot_capacity FOREIGN KEY (
        municipality_id, ward_id, collection_date, slot_code
    ) REFERENCES slot_capacities (municipality_id, ward_id, collection_date, slot_code),
    CONSTRAINT chk_pickup_slot_code CHECK (slot_code IN ('MORNING', 'AFTERNOON', 'EVENING')),
    CONSTRAINT chk_pickup_status CHECK (status IN (
        'PENDING', 'APPROVED', 'SCHEDULED', 'ASSIGNED', 'ON_THE_WAY', 'ARRIVED',
        'COLLECTED', 'CANCELLED', 'FAILED'
    )),
    INDEX ix_pickup_user_created (user_id, municipality_id, created_at),
    INDEX ix_pickup_ward_schedule (municipality_id, ward_id, collection_date, slot_code, status)
) ENGINE=InnoDB;



CREATE TABLE pickup_status_events (
    id CHAR(36) NOT NULL,
    pickup_request_id CHAR(36) NOT NULL,
    actor_user_id CHAR(36) NOT NULL,
    event_type VARCHAR(24) NOT NULL,
    previous_status VARCHAR(32) NULL,
    new_status VARCHAR(32) NOT NULL,
    previous_date DATE NULL,
    new_date DATE NOT NULL,
    previous_slot_code VARCHAR(24) NULL,
    new_slot_code VARCHAR(24) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_pickup_events_request FOREIGN KEY (pickup_request_id)
        REFERENCES pickup_requests (id),
    CONSTRAINT fk_pickup_events_actor FOREIGN KEY (actor_user_id)
        REFERENCES cc_users (id),
    CONSTRAINT chk_pickup_event_type CHECK (event_type IN ('CREATED', 'CANCELLED', 'RESCHEDULED')),
    INDEX ix_pickup_events_order (pickup_request_id, created_at, id)
) ENGINE=InnoDB;
