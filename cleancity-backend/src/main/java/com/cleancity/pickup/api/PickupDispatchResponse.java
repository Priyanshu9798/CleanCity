package com.cleancity.pickup.api;

import java.time.LocalDate;

import com.cleancity.pickup.model.PickupStatus;
import com.cleancity.scheduling.model.PickupSlot;

public record PickupDispatchResponse(
		String id,
		String citizenId,
		String citizenName,
		String addressId,
		String addressLabel,
		String addressLine,
		Long municipalityId,
		Long wardId,
		String category,
		LocalDate date,
		String slotId,
		String status,
		String notes,
		String assignedWorkerId) {

	public static PickupDispatchResponse from(PickupDispatchProjection projection) {
		PickupSlot slot = projection.getSlot();
		PickupStatus status = projection.getStatus();
		return new PickupDispatchResponse(
				projection.getId(),
				projection.getCitizenId(),
				projection.getCitizenName(),
				projection.getAddressId(),
				projection.getAddressLabel(),
				projection.getAddressLine(),
				projection.getMunicipalityId(),
				projection.getWardId(),
				projection.getCategory(),
				projection.getDate(),
				slot.name(),
				status.name(),
				projection.getNotes(),
				projection.getAssignedWorkerId());
	}
}
