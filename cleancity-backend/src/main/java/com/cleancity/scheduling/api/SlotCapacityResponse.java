package com.cleancity.scheduling.api;

import java.time.LocalDate;

import com.cleancity.scheduling.model.SlotCapacity;

public record SlotCapacityResponse(
		Long wardId,
		LocalDate date,
		String slotId,
		String label,
		int capacity,
		int reservedCount,
		int remaining) {

	public static SlotCapacityResponse from(SlotCapacity capacity) {
		return new SlotCapacityResponse(
				capacity.getWardId(),
				capacity.getCollectionDate(),
				capacity.getSlot().name(),
				capacity.getSlot().getLabel(),
				capacity.getMaxCapacity(),
				capacity.getReservedCount(),
				capacity.getMaxCapacity() - capacity.getReservedCount());
	}
}
