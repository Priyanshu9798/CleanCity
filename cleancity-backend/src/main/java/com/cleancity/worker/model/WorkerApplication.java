package com.cleancity.worker.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import com.cleancity.identity.model.UserAccount;

@Entity
@Table(name = "worker_applications")
public class WorkerApplication {

	@Id
	@Column(length = 36, nullable = false, updatable = false)
	private String id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false, updatable = false)
	private UserAccount user;

	@Column(name = "municipality_id", nullable = false, updatable = false)
	private Long municipalityId;

	@Column(name = "ward_id", nullable = false, updatable = false)
	private Long wardId;

	@Column(nullable = false, length = 1000)
	private String reference;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 32)
	private WorkerApplicationStatus status;

	@Column(name = "review_reason", length = 1000)
	private String reviewReason;

	@Column(name = "reviewed_by", length = 36)
	private String reviewedBy;

	@Column(name = "reviewed_at")
	private Instant reviewedAt;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected WorkerApplication() {
	}

	public WorkerApplication(String id, UserAccount user, String reference) {
		this.id = id;
		this.user = user;
		this.municipalityId = user.getMunicipalityId();
		this.wardId = user.getWardId();
		this.reference = reference;
		this.status = WorkerApplicationStatus.PENDING_VERIFICATION;
	}

	@PrePersist
	void initializeTimestamps() {
		Instant now = Instant.now();
		createdAt = now;
		updatedAt = now;
	}

	@PreUpdate
	void updateTimestamp() {
		updatedAt = Instant.now();
	}

	public String getId() {
		return id;
	}

	public UserAccount getUser() {
		return user;
	}

	public String getUserId() {
		return user.getId();
	}

	public Long getMunicipalityId() {
		return municipalityId;
	}

	public Long getWardId() {
		return wardId;
	}

	public String getReference() {
		return reference;
	}

	public WorkerApplicationStatus getStatus() {
		return status;
	}

	public String getReviewReason() {
		return reviewReason;
	}

	public String getReviewedBy() {
		return reviewedBy;
	}

	public Instant getReviewedAt() {
		return reviewedAt;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public void markEmailVerified() {
		status = WorkerApplicationStatus.PENDING;
	}

	public WorkerApplicationStatus resubmit(String reference) {
		WorkerApplicationStatus previousStatus = status;
		this.reference = reference;
		status = WorkerApplicationStatus.PENDING;
		reviewReason = null;
		reviewedBy = null;
		reviewedAt = null;
		return previousStatus;
	}

	public WorkerApplicationStatus review(
			WorkerApplicationStatus newStatus,
			String reason,
			String reviewerId,
			Instant reviewedAt) {
		WorkerApplicationStatus previousStatus = status;
		status = newStatus;
		reviewReason = reason;
		reviewedBy = reviewerId;
		this.reviewedAt = reviewedAt;
		return previousStatus;
	}
}
