CREATE TABLE worker_shifts (
    id CHAR(36) NOT NULL,
    worker_id CHAR(36) NOT NULL,
    municipality_id BIGINT NOT NULL,
    ward_id BIGINT NOT NULL,
    started_at TIMESTAMP(6) NOT NULL,
    ended_at TIMESTAMP(6) NULL,
    active_worker_id CHAR(36) GENERATED ALWAYS AS (
        CASE WHEN ended_at IS NULL THEN worker_id ELSE NULL END
    ) STORED,
    PRIMARY KEY (id),
    UNIQUE KEY uk_worker_shifts_active_worker (active_worker_id),
    KEY ix_worker_shifts_worker_started (worker_id, started_at),
    CONSTRAINT fk_worker_shifts_scope FOREIGN KEY (worker_id, municipality_id, ward_id)
        REFERENCES cc_users (id, municipality_id, ward_id)
);

CREATE TABLE pickup_collections (
    pickup_request_id CHAR(36) NOT NULL,
    worker_id CHAR(36) NOT NULL,
    weight_kg DECIMAL(8, 2) NOT NULL,
    segregation_status VARCHAR(16) NOT NULL,
    collected_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (pickup_request_id),
    KEY ix_pickup_collections_worker_collected (worker_id, collected_at),
    CONSTRAINT fk_pickup_collections_pickup FOREIGN KEY (pickup_request_id)
        REFERENCES pickup_requests (id),
    CONSTRAINT fk_pickup_collections_worker FOREIGN KEY (worker_id)
        REFERENCES cc_users (id),
    CONSTRAINT chk_pickup_collection_weight CHECK (weight_kg > 0),
    CONSTRAINT chk_pickup_collection_segregation CHECK (
        segregation_status IN ('CORRECT', 'MIXED')
    )
);

CREATE TABLE pickup_collection_evidence (
    id CHAR(36) NOT NULL,
    pickup_request_id CHAR(36) NOT NULL,
    worker_id CHAR(36) NOT NULL,
    evidence_type VARCHAR(16) NOT NULL,
    object_key VARCHAR(512) NOT NULL,
    content_type VARCHAR(32) NOT NULL,
    size_bytes BIGINT NOT NULL,
    sha256 CHAR(64) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_pickup_evidence_object_key (object_key),
    KEY ix_pickup_evidence_request_type (pickup_request_id, evidence_type),
    CONSTRAINT fk_pickup_evidence_collection FOREIGN KEY (pickup_request_id)
        REFERENCES pickup_collections (pickup_request_id) ON DELETE CASCADE,
    CONSTRAINT fk_pickup_evidence_worker FOREIGN KEY (worker_id)
        REFERENCES cc_users (id),
    CONSTRAINT chk_pickup_evidence_type CHECK (evidence_type IN ('BEFORE', 'AFTER')),
    CONSTRAINT chk_pickup_evidence_content_type CHECK (
        content_type IN ('image/jpeg', 'image/png', 'image/webp')
    ),
    CONSTRAINT chk_pickup_evidence_size CHECK (size_bytes BETWEEN 1 AND 10485760)
);

ALTER TABLE pickup_status_events
    DROP CHECK chk_pickup_event_type,
    ADD CONSTRAINT chk_pickup_event_type CHECK (event_type IN (
        'CREATED', 'CANCELLED', 'RESCHEDULED', 'APPROVED', 'SCHEDULED',
        'ASSIGNED', 'REASSIGNED', 'ON_THE_WAY', 'ARRIVED', 'COLLECTED', 'FAILED'
    ));
