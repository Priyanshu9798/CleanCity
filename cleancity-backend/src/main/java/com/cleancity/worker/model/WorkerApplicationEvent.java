package com.cleancity.worker.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "worker_application_events")
public class WorkerApplicationEvent {

	@Id
	@Column(length = 36, nullable = false, updatable = false)
	private String id;

	@Column(name = "application_id", length = 36, nullable = false, updatable = false)
	private String applicationId;

	@Column(name = "actor_user_id", length = 36, nullable = false, updatable = false)
	private String actorUserId;

	@Column(name = "event_type", nullable = false, length = 32, updatable = false)
	private String eventType;

	@Enumerated(EnumType.STRING)
	@Column(name = "previous_status", length = 32, updatable = false)
	private WorkerApplicationStatus previousStatus;

	@Enumerated(EnumType.STRING)
	@Column(name = "new_status", nullable = false, length = 32, updatable = false)
	private WorkerApplicationStatus newStatus;

	@Column(length = 1000, updatable = false)
	private String reason;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected WorkerApplicationEvent() {
	}

	public WorkerApplicationEvent(
			String id,
			String applicationId,
			String actorUserId,
			String eventType,
			WorkerApplicationStatus previousStatus,
			WorkerApplicationStatus newStatus,
			String reason) {
		this.id = id;
		this.applicationId = applicationId;
		this.actorUserId = actorUserId;
		this.eventType = eventType;
		this.previousStatus = previousStatus;
		this.newStatus = newStatus;
		this.reason = reason;
	}

	@PrePersist
	void initializeTimestamp() {
		createdAt = Instant.now();
	}
}
