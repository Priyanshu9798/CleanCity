package com.cleancity.scheduling.api;

import java.time.LocalDate;

import com.cleancity.scheduling.model.PickupSlot;
import com.cleancity.scheduling.model.SlotCapacity;

public record SlotAvailabilityResponse(
		Long wardId,
		LocalDate date,
		String slotId,
		String label,
		boolean configured,
		int capacity,
		int reservedCount,
		int remaining,
		boolean available) {

	public static SlotAvailabilityResponse from(
			Long wardId,
			LocalDate date,
			PickupSlot slot,
			SlotCapacity capacity) {
		int limit = capacity == null ? 0 : capacity.getMaxCapacity();
		int reserved = capacity == null ? 0 : capacity.getReservedCount();
		int remaining = Math.max(0, limit - reserved);
		return new SlotAvailabilityResponse(
				wardId,
				date,
				slot.name(),
				slot.getLabel(),
				capacity != null,
				limit,
				reserved,
				remaining,
				capacity != null && remaining > 0);
	}
}
