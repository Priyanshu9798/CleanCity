package com.cleancity.pickup.api;

import java.time.Instant;
import java.time.LocalDate;

import com.cleancity.pickup.model.PickupStatusEvent;

public record PickupStatusEventResponse(
		String eventType,
		String previousStatus,
		String status,
		LocalDate previousDate,
		LocalDate date,
		String previousSlotId,
		String slotId,
		String reason,
		Instant occurredAt) {

	public static PickupStatusEventResponse from(PickupStatusEvent event) {
		return new PickupStatusEventResponse(
				event.getEventType(),
				event.getPreviousStatus() == null ? null : event.getPreviousStatus().name(),
				event.getNewStatus().name(),
				event.getPreviousDate(),
				event.getNewDate(),
				event.getPreviousSlot() == null ? null : event.getPreviousSlot().name(),
				event.getNewSlot().name(),
				event.getReason(),
				event.getCreatedAt());
	}
}
