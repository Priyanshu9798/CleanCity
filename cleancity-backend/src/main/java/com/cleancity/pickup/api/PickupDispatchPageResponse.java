package com.cleancity.pickup.api;

import java.util.List;

import org.springframework.data.domain.Page;

public record PickupDispatchPageResponse(
		List<PickupDispatchResponse> items,
		int page,
		int size,
		long totalElements,
		int totalPages) {

	public static PickupDispatchPageResponse from(Page<PickupDispatchProjection> requests) {
		return new PickupDispatchPageResponse(
				requests.getContent().stream().map(PickupDispatchResponse::from).toList(),
				requests.getNumber(),
				requests.getSize(),
				requests.getTotalElements(),
				requests.getTotalPages());
	}
}
