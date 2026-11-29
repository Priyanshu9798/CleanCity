package com.cleancity.address.api;

import java.time.Instant;

import com.cleancity.address.model.Address;

public record AddressResponse(
		String id,
		String label,
		String address,
		Long municipalityId,
		Long wardId,
		Instant createdAt,
		Instant updatedAt) {

	public static AddressResponse from(Address address) {
		return new AddressResponse(
				address.getId(),
				address.getLabel(),
				address.getAddressLine(),
				address.getMunicipalityId(),
				address.getWardId(),
				address.getCreatedAt(),
				address.getUpdatedAt());
	}
}
