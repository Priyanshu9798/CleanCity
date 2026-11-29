package com.cleancity.pickup.api;

import java.util.List;

import org.springframework.data.domain.Page;

import com.cleancity.identity.model.UserAccount;

public record AdminWorkerPageResponse(
		List<AdminWorkerResponse> items,
		int page,
		int size,
		long totalElements,
		int totalPages) {

	public static AdminWorkerPageResponse from(Page<UserAccount> workers) {
		return new AdminWorkerPageResponse(
				workers.getContent().stream().map(AdminWorkerResponse::from).toList(),
				workers.getNumber(),
				workers.getSize(),
				workers.getTotalElements(),
				workers.getTotalPages());
	}
}
