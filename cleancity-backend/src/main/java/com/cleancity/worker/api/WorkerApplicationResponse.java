package com.cleancity.worker.api;

import java.time.Instant;

import com.cleancity.identity.model.Role;
import com.cleancity.worker.model.WorkerApplication;

public record WorkerApplicationResponse(
		String id,
		String applicantId,
		String name,
		String email,
		Role role,
		Long municipalityId,
		Long wardId,
		String reference,
		String status,
		String reason,
		Instant createdAt,
		Instant reviewedAt) {

	public static WorkerApplicationResponse from(WorkerApplication application) {
		return new WorkerApplicationResponse(
				application.getId(),
				application.getUserId(),
				application.getUser().getDisplayName(),
				application.getUser().getEmail(),
				application.getUser().getRole(),
				application.getMunicipalityId(),
				application.getWardId(),
				application.getReference(),
				application.getStatus().name(),
				application.getReviewReason(),
				application.getCreatedAt(),
				application.getReviewedAt());
	}
}
