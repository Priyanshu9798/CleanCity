package com.cleancity.identity.api;

import java.time.Instant;

import com.cleancity.identity.model.UserAccount;

public record AdminUserResponse(
		String id,
		String name,
		String email,
		String role,
		String accountStatus,
		boolean emailVerified,
		Long municipalityId,
		Long wardId,
		Instant createdAt) {

	public static AdminUserResponse from(UserAccount account) {
		return new AdminUserResponse(
				account.getId(),
				account.getDisplayName(),
				account.getEmail(),
				account.getRole().name(),
				account.getAccountStatus().name(),
				account.isEmailVerified(),
				account.getMunicipalityId(),
				account.getWardId(),
				account.getCreatedAt());
	}
}
