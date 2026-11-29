package com.cleancity.pickup.model;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "pickup_collection_evidence")
public class PickupCollectionEvidence {

	@Id
	@Column(length = 36, nullable = false, updatable = false)
	private String id;

	@Column(name = "pickup_request_id", length = 36, nullable = false, updatable = false)
	private String pickupRequestId;

	@Column(name = "worker_id", length = 36, nullable = false, updatable = false)
	private String workerId;

	@Enumerated(EnumType.STRING)
	@Column(name = "evidence_type", length = 16, nullable = false, updatable = false)
	private CollectionEvidenceType evidenceType;

	@Column(name = "object_key", length = 512, nullable = false, unique = true, updatable = false)
	private String objectKey;

	@Column(name = "content_type", length = 32, nullable = false, updatable = false)
	private String contentType;

	@Column(name = "size_bytes", nullable = false, updatable = false)
	private long sizeBytes;

	@Column(length = 64, nullable = false, updatable = false)
	private String sha256;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected PickupCollectionEvidence() {
	}

	public PickupCollectionEvidence(
			String pickupRequestId,
			String workerId,
			CollectionEvidenceType evidenceType,
			String objectKey,
			String contentType,
			long sizeBytes,
			String sha256) {
		this.id = UUID.randomUUID().toString();
		this.pickupRequestId = pickupRequestId;
		this.workerId = workerId;
		this.evidenceType = evidenceType;
		this.objectKey = objectKey;
		this.contentType = contentType;
		this.sizeBytes = sizeBytes;
		this.sha256 = sha256;
		this.createdAt = Instant.now();
	}

	@PrePersist
	void initializeId() {
		if (id == null) {
			id = UUID.randomUUID().toString();
		}
		if (createdAt == null) {
			createdAt = Instant.now();
		}
	}

	public String getId() {
		return id;
	}

	public String getPickupRequestId() {
		return pickupRequestId;
	}

	public String getWorkerId() {
		return workerId;
	}

	public CollectionEvidenceType getEvidenceType() {
		return evidenceType;
	}

	public String getObjectKey() {
		return objectKey;
	}

	public String getContentType() {
		return contentType;
	}

	public long getSizeBytes() {
		return sizeBytes;
	}

	public String getSha256() {
		return sha256;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
