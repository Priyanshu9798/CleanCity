package com.cleancity.pickup.api;

import java.util.List;

import org.springframework.data.domain.Page;

public record WorkerTaskPageResponse(
		List<PickupDispatchResponse> items,
		int page,
		int size,
		long totalElements,
		int totalPages) {

	public static WorkerTaskPageResponse from(Page<PickupDispatchProjection> tasks) {
		return new WorkerTaskPageResponse(
				tasks.getContent().stream().map(PickupDispatchResponse::from).toList(),
				tasks.getNumber(),
				tasks.getSize(),
				tasks.getTotalElements(),
				tasks.getTotalPages());
	}
}
