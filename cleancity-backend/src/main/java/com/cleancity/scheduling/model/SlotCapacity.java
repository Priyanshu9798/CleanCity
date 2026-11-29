package com.cleancity.scheduling.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

@Entity
@Table(name = "slot_capacities")
@IdClass(SlotCapacityId.class)
public class SlotCapacity {

	@Id
	@Column(name = "municipality_id", nullable = false)
	private Long municipalityId;

	@Id
	@Column(name = "ward_id", nullable = false)
	private Long wardId;

	@Id
	@Column(name = "collection_date", nullable = false)
	private java.time.LocalDate collectionDate;

	@Id
	@Enumerated(EnumType.STRING)
	@Column(name = "slot_code", nullable = false, length = 24)
	private PickupSlot slot;

	@Column(name = "max_capacity", nullable = false)
	private int maxCapacity;

	@Column(name = "reserved_count", nullable = false)
	private int reservedCount;

	protected SlotCapacity() {
	}

	public SlotCapacity(
			Long municipalityId,
			Long wardId,
			java.time.LocalDate collectionDate,
			PickupSlot slot,
			int maxCapacity) {
		this.municipalityId = municipalityId;
		this.wardId = wardId;
		this.collectionDate = collectionDate;
		this.slot = slot;
		this.maxCapacity = maxCapacity;
		this.reservedCount = 0;
	}

	public Long getMunicipalityId() {
		return municipalityId;
	}

	public Long getWardId() {
		return wardId;
	}

	public java.time.LocalDate getCollectionDate() {
		return collectionDate;
	}

	public PickupSlot getSlot() {
		return slot;
	}

	public int getMaxCapacity() {
		return maxCapacity;
	}

	public int getReservedCount() {
		return reservedCount;
	}

	public void setMaxCapacity(int maxCapacity) {
		this.maxCapacity = maxCapacity;
	}
}
