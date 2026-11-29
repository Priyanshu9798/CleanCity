package com.cleancity.pickup.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import com.cleancity.scheduling.model.PickupSlot;

@Entity
@Table(name = "pickup_status_events")
public class PickupStatusEvent {

	@Id
	@Column(length = 36, nullable = false, updatable = false)
	private String id;

	@Column(name = "pickup_request_id", length = 36, nullable = false, updatable = false)
	private String pickupRequestId;

	@Column(name = "actor_user_id", length = 36, nullable = false, updatable = false)
	private String actorUserId;

	@Column(name = "event_type", nullable = false, length = 24, updatable = false)
	private String eventType;

	@Enumerated(EnumType.STRING)
	@Column(name = "previous_status", length = 32, updatable = false)
	private PickupStatus previousStatus;

	@Enumerated(EnumType.STRING)
	@Column(name = "new_status", nullable = false, length = 32, updatable = false)
	private PickupStatus newStatus;

	@Column(name = "previous_date", updatable = false)
	private LocalDate previousDate;

	@Column(name = "new_date", nullable = false, updatable = false)
	private LocalDate newDate;

	@Enumerated(EnumType.STRING)
	@Column(name = "previous_slot_code", length = 24, updatable = false)
	private PickupSlot previousSlot;

	@Column(name = "previous_worker_id", length = 36, updatable = false)
	private String previousWorkerId;

	@Column(name = "new_worker_id", length = 36, updatable = false)
	private String newWorkerId;

	@Column(length = 1000, updatable = false)
	private String reason;

	@Enumerated(EnumType.STRING)
	@Column(name = "new_slot_code", nullable = false, length = 24, updatable = false)
	private PickupSlot newSlot;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected PickupStatusEvent() {
	}

	private PickupStatusEvent(
			String pickupRequestId,
			String actorUserId,
			String eventType,
			PickupStatus previousStatus,
			PickupStatus newStatus,
			LocalDate previousDate,
			LocalDate newDate,
			PickupSlot previousSlot,
			PickupSlot newSlot,
			String previousWorkerId,
			String newWorkerId,
			String reason) {
		this.id = UUID.randomUUID().toString();
		this.pickupRequestId = pickupRequestId;
		this.actorUserId = actorUserId;
		this.eventType = eventType;
		this.previousStatus = previousStatus;
		this.newStatus = newStatus;
		this.previousDate = previousDate;
		this.newDate = newDate;
		this.previousSlot = previousSlot;
		this.newSlot = newSlot;
		this.previousWorkerId = previousWorkerId;
		this.newWorkerId = newWorkerId;
		this.reason = reason;
	}

	public static PickupStatusEvent created(PickupRequest request, String actorUserId) {
		return new PickupStatusEvent(
				request.getId(),
				actorUserId,
				"CREATED",
				null,
				request.getStatus(),
				null,
				request.getCollectionDate(),
				null,
				request.getSlot(),
				null,
				null,
				null);
	}

	public static PickupStatusEvent cancelled(
			PickupRequest request,
			String actorUserId,
			PickupStatus previousStatus) {
		return new PickupStatusEvent(
				request.getId(),
				actorUserId,
				"CANCELLED",
				previousStatus,
				request.getStatus(),
				request.getCollectionDate(),
				request.getCollectionDate(),
				request.getSlot(),
				request.getSlot(),
				null,
				null,
				null);
	}

	public static PickupStatusEvent rescheduled(
			PickupRequest request,
			String actorUserId,
			PickupStatus previousStatus,
			LocalDate previousDate,
			PickupSlot previousSlot) {
		return new PickupStatusEvent(
				request.getId(),
				actorUserId,
				"RESCHEDULED",
				previousStatus,
				request.getStatus(),
				previousDate,
				request.getCollectionDate(),
				previousSlot,
				request.getSlot(),
				null,
				null,
				null);
	}

	public static PickupStatusEvent transition(
			PickupRequest request,
			String actorUserId,
			String eventType,
			PickupStatus previousStatus,
			String previousWorkerId,
			String reason) {
		return new PickupStatusEvent(
				request.getId(),
				actorUserId,
				eventType,
				previousStatus,
				request.getStatus(),
				request.getCollectionDate(),
				request.getCollectionDate(),
				request.getSlot(),
				request.getSlot(),
				previousWorkerId,
				request.getAssignedWorkerId(),
				reason);
	}

	public static PickupStatusEvent collected(PickupRequest request, String actorUserId, PickupStatus previousStatus) {
		return transition(request, actorUserId, "COLLECTED", previousStatus, request.getAssignedWorkerId(), null);
	}

	@PrePersist
	void initializeTimestamp() {
		createdAt = Instant.now();
	}

	public String getEventType() {
		return eventType;
	}

	public PickupStatus getPreviousStatus() {
		return previousStatus;
	}

	public PickupStatus getNewStatus() {
		return newStatus;
	}

	public LocalDate getPreviousDate() {
		return previousDate;
	}

	public LocalDate getNewDate() {
		return newDate;
	}

	public PickupSlot getPreviousSlot() {
		return previousSlot;
	}

	public PickupSlot getNewSlot() {
		return newSlot;
	}

	public String getPreviousWorkerId() {
		return previousWorkerId;
	}

	public String getNewWorkerId() {
		return newWorkerId;
	}

	public String getReason() {
		return reason;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
