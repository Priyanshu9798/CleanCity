package com.cleancity.pickup.model;

import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import com.cleancity.scheduling.model.PickupSlot;
import com.cleancity.identity.model.UserAccount;
import com.cleancity.address.model.Address;

@Entity
@Table(name = "pickup_requests")
public class PickupRequest {

	@Id
	@Column(length = 36, nullable = false, updatable = false)
	private String id;

	@Column(name = "user_id", length = 36, nullable = false, updatable = false)
	private String userId;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", referencedColumnName = "id", insertable = false, updatable = false)
	private UserAccount citizen;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "address_id", referencedColumnName = "id", insertable = false, updatable = false)
	private Address address;

	@Column(name = "municipality_id", nullable = false, updatable = false)
	private Long municipalityId;

	@Column(name = "ward_id", nullable = false, updatable = false)
	private Long wardId;

	@Column(name = "assigned_worker_id", length = 36)
	private String assignedWorkerId;

	@Column(name = "address_id", length = 36, nullable = false, updatable = false)
	private String addressId;

	@Column(name = "collection_date", nullable = false)
	private LocalDate collectionDate;

	@Enumerated(EnumType.STRING)
	@Column(name = "slot_code", nullable = false, length = 24)
	private PickupSlot slot;

	@Column(nullable = false, length = 60)
	private String category;

	@Column(length = 1000)
	private String notes;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 32)
	private PickupStatus status;

	@Column(name = "idempotency_key", nullable = false, length = 100, updatable = false)
	private String idempotencyKey;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected PickupRequest() {
	}

	public PickupRequest(
			String id,
			String userId,
			Long municipalityId,
			Long wardId,
			String addressId,
			LocalDate collectionDate,
			PickupSlot slot,
			String category,
			String notes,
			String idempotencyKey) {
		this.id = id;
		this.userId = userId;
		this.municipalityId = municipalityId;
		this.wardId = wardId;
		this.addressId = addressId;
		this.collectionDate = collectionDate;
		this.slot = slot;
		this.category = category;
		this.notes = notes;
		this.status = PickupStatus.PENDING;
		this.idempotencyKey = idempotencyKey;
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

	public String getUserId() {
		return userId;
	}

	public Long getMunicipalityId() {
		return municipalityId;
	}

	public Long getWardId() {
		return wardId;
	}

	public String getAssignedWorkerId() {
		return assignedWorkerId;
	}

	public String getAddressId() {
		return addressId;
	}

	public LocalDate getCollectionDate() {
		return collectionDate;
	}

	public PickupSlot getSlot() {
		return slot;
	}

	public String getCategory() {
		return category;
	}

	public String getNotes() {
		return notes;
	}

	public PickupStatus getStatus() {
		return status;
	}

	public String getIdempotencyKey() {
		return idempotencyKey;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public void cancel() {
		status = PickupStatus.CANCELLED;
	}

	public void reschedule(LocalDate newDate, PickupSlot newSlot) {
		collectionDate = newDate;
		slot = newSlot;
	}

	public void approve() {
		status = PickupStatus.APPROVED;
	}

	public void schedule() {
		status = PickupStatus.SCHEDULED;
	}

	public void assignTo(String workerId) {
		assignedWorkerId = workerId;
		status = PickupStatus.ASSIGNED;
	}

	public void startRoute() {
		status = PickupStatus.ON_THE_WAY;
	}

	public void markArrived() {
		status = PickupStatus.ARRIVED;
	}

	public void markCollected() {
		status = PickupStatus.COLLECTED;
	}

	public void fail() {
		status = PickupStatus.FAILED;
	}
}
