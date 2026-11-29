package com.cleancity.pickup.api;

import com.cleancity.identity.model.UserAccount;

public record AdminWorkerResponse(
		String id,
		String name,
		String email,
		Long municipalityId,
		Long wardId) {

	public static AdminWorkerResponse from(UserAccount worker) {
		return new AdminWorkerResponse(
				worker.getId(),
				worker.getDisplayName(),
				worker.getEmail(),
				worker.getMunicipalityId(),
				worker.getWardId());
	}
}
