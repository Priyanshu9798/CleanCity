package com.cleancity.identity.api;

import java.util.List;

import org.springframework.data.domain.Page;

import com.cleancity.identity.model.UserAccount;

public record AdminUserPageResponse(
		List<AdminUserResponse> items,
		int page,
		int size,
		long totalElements,
		int totalPages) {

	public static AdminUserPageResponse from(Page<UserAccount> accounts) {
		return new AdminUserPageResponse(
				accounts.getContent().stream().map(AdminUserResponse::from).toList(),
				accounts.getNumber(),
				accounts.getSize(),
				accounts.getTotalElements(),
				accounts.getTotalPages());
	}
}
