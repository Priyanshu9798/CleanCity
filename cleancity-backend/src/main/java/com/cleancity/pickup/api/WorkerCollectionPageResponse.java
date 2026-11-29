package com.cleancity.pickup.api;

import java.util.List;

import org.springframework.data.domain.Page;

public record WorkerCollectionPageResponse(
		List<WorkerCollectionResponse> items,
		int page,
		int size,
		long totalElements,
		int totalPages) {

	public static WorkerCollectionPageResponse from(Page<WorkerCollectionProjection> collections) {
		return new WorkerCollectionPageResponse(
				collections.getContent().stream().map(WorkerCollectionResponse::from).toList(),
				collections.getNumber(),
				collections.getSize(),
				collections.getTotalElements(),
				collections.getTotalPages());
	}
}
