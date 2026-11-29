package com.cleancity.pickup.model;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "pickup_collections")
public class PickupCollection {

	@Id
	@Column(name = "pickup_request_id", length = 36, nullable = false, updatable = false)
	private String pickupRequestId;

	@Column(name = "worker_id", length = 36, nullable = false, updatable = false)
	private String workerId;

	@Column(name = "weight_kg", precision = 8, scale = 2, nullable = false, updatable = false)
	private BigDecimal weightKg;

	@Enumerated(EnumType.STRING)
	@Column(name = "segregation_status", length = 16, nullable = false, updatable = false)
	private CollectionSegregation segregationStatus;

	@Column(name = "collected_at", nullable = false, updatable = false)
	private Instant collectedAt;

	protected PickupCollection() {
	}

	public PickupCollection(
			String pickupRequestId,
			String workerId,
			BigDecimal weightKg,
			CollectionSegregation segregationStatus,
			Instant collectedAt) {
		this.pickupRequestId = pickupRequestId;
		this.workerId = workerId;
		this.weightKg = weightKg;
		this.segregationStatus = segregationStatus;
		this.collectedAt = collectedAt;
	}

	public String getPickupRequestId() {
		return pickupRequestId;
	}

	public String getWorkerId() {
		return workerId;
	}

	public BigDecimal getWeightKg() {
		return weightKg;
	}

	public CollectionSegregation getSegregationStatus() {
		return segregationStatus;
	}

	public Instant getCollectedAt() {
		return collectedAt;
	}
}
