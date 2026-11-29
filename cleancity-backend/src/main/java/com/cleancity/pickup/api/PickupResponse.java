package com.cleancity.pickup.api;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import com.cleancity.pickup.model.PickupRequest;
import com.cleancity.pickup.model.PickupStatusEvent;

public record PickupResponse(
		String id,
		String addressId,
		Long municipalityId,
		Long wardId,
		String category,
		LocalDate date,
		String slotId,
		String slot,
		String status,
		String notes,
		Instant createdAt,
		Instant updatedAt,
		List<PickupStatusEventResponse> statusHistory) {

	public static PickupResponse from(PickupRequest request, List<PickupStatusEvent> history) {
		return new PickupResponse(
				request.getId(),
				request.getAddressId(),
				request.getMunicipalityId(),
				request.getWardId(),
				request.getCategory(),
				request.getCollectionDate(),
				request.getSlot().name(),
				request.getSlot().getLabel(),
				request.getStatus().name(),
				request.getNotes(),
				request.getCreatedAt(),
				request.getUpdatedAt(),
				history.stream().map(PickupStatusEventResponse::from).toList());
	}
}
