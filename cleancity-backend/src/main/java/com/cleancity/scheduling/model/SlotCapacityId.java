package com.cleancity.scheduling.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;

public class SlotCapacityId implements Serializable {

	private Long municipalityId;
	private Long wardId;
	private LocalDate collectionDate;
	private PickupSlot slot;

	public SlotCapacityId() {
	}

	public SlotCapacityId(Long municipalityId, Long wardId, LocalDate collectionDate, PickupSlot slot) {
		this.municipalityId = municipalityId;
		this.wardId = wardId;
		this.collectionDate = collectionDate;
		this.slot = slot;
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		if (!(other instanceof SlotCapacityId that)) {
			return false;
		}
		return Objects.equals(municipalityId, that.municipalityId)
				&& Objects.equals(wardId, that.wardId)
				&& Objects.equals(collectionDate, that.collectionDate)
				&& slot == that.slot;
	}

	@Override
	public int hashCode() {
		return Objects.hash(municipalityId, wardId, collectionDate, slot);
	}
}
