package com.cleancity.worker.api;

import java.util.List;

import org.springframework.data.domain.Page;

import com.cleancity.worker.model.WorkerApplication;

public record WorkerApplicationPageResponse(
		List<WorkerApplicationResponse> items,
		int page,
		int size,
		long totalElements,
		int totalPages) {

	public static WorkerApplicationPageResponse from(Page<WorkerApplication> applications) {
		return new WorkerApplicationPageResponse(
				applications.getContent().stream().map(WorkerApplicationResponse::from).toList(),
				applications.getNumber(),
				applications.getSize(),
				applications.getTotalElements(),
				applications.getTotalPages());
	}
}
