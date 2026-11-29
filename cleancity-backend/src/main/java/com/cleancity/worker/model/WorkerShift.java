package com.cleancity.worker.model;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "worker_shifts")
public class WorkerShift {

	@Id
	@Column(length = 36, nullable = false, updatable = false)
	private String id;

	@Column(name = "worker_id", length = 36, nullable = false, updatable = false)
	private String workerId;

	@Column(name = "municipality_id", nullable = false, updatable = false)
	private Long municipalityId;

	@Column(name = "ward_id", nullable = false, updatable = false)
	private Long wardId;

	@Column(name = "started_at", nullable = false, updatable = false)
	private Instant startedAt;

	@Column(name = "ended_at")
	private Instant endedAt;

	protected WorkerShift() {
	}

	public WorkerShift(String workerId, Long municipalityId, Long wardId, Instant startedAt) {
		this.id = UUID.randomUUID().toString();
		this.workerId = workerId;
		this.municipalityId = municipalityId;
		this.wardId = wardId;
		this.startedAt = startedAt;
	}

	@PrePersist
	void initializeId() {
		if (id == null) {
			id = UUID.randomUUID().toString();
		}
	}

	public String getId() {
		return id;
	}

	public String getWorkerId() {
		return workerId;
	}

	public Long getMunicipalityId() {
		return municipalityId;
	}

	public Long getWardId() {
		return wardId;
	}

	public Instant getStartedAt() {
		return startedAt;
	}

	public Instant getEndedAt() {
		return endedAt;
	}

	public void end(Instant endedAt) {
		if (this.endedAt != null) {
			throw new IllegalStateException("The worker shift has already ended.");
		}
		this.endedAt = endedAt;
	}
}
