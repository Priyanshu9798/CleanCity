ALTER TABLE cc_users
    ADD CONSTRAINT uk_cc_users_assignment_scope
        UNIQUE (id, municipality_id, ward_id);

ALTER TABLE pickup_requests
    ADD COLUMN assigned_worker_id CHAR(36) NULL AFTER ward_id;

ALTER TABLE pickup_requests
    ADD CONSTRAINT fk_pickup_assigned_worker_scope FOREIGN KEY (
        assigned_worker_id, municipality_id, ward_id
    ) REFERENCES cc_users (id, municipality_id, ward_id);

ALTER TABLE pickup_requests
    ADD INDEX ix_pickup_worker_schedule (
        assigned_worker_id, collection_date, status
    );

ALTER TABLE pickup_status_events
    ADD COLUMN previous_worker_id CHAR(36) NULL AFTER previous_slot_code;

ALTER TABLE pickup_status_events
    ADD COLUMN new_worker_id CHAR(36) NULL AFTER previous_worker_id;

ALTER TABLE pickup_status_events
    ADD COLUMN reason VARCHAR(1000) NULL AFTER new_worker_id;

ALTER TABLE pickup_status_events
    ADD CONSTRAINT fk_pickup_events_previous_worker FOREIGN KEY (previous_worker_id)
        REFERENCES cc_users (id);

ALTER TABLE pickup_status_events
    ADD CONSTRAINT fk_pickup_events_new_worker FOREIGN KEY (new_worker_id)
        REFERENCES cc_users (id);

ALTER TABLE pickup_status_events
    DROP CHECK chk_pickup_event_type;

ALTER TABLE pickup_status_events
    ADD CONSTRAINT chk_pickup_event_type CHECK (event_type IN (
        'CREATED', 'CANCELLED', 'RESCHEDULED', 'APPROVED', 'SCHEDULED',
        'ASSIGNED', 'REASSIGNED', 'ON_THE_WAY', 'ARRIVED', 'FAILED'
    ));
