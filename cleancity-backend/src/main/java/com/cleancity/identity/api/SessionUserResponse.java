package com.cleancity.identity.api;

import com.cleancity.identity.model.Role;
import com.cleancity.identity.model.UserAccount;
import com.cleancity.identity.security.CleanCityUserDetails;

public record SessionUserResponse(
		String id,
		String name,
		String email,
		String phone,
		Role role,
		Long municipalityId,
		Long wardId) {

	public static SessionUserResponse from(CleanCityUserDetails user) {
		return new SessionUserResponse(
				user.getId(),
				user.getDisplayName(),
				user.getUsername(),
				user.getPhoneNumber(),
				user.getRole(),
				user.getMunicipalityId(),
				user.getWardId());
	}

	public static SessionUserResponse from(UserAccount account) {
		return new SessionUserResponse(
				account.getId(),
				account.getDisplayName(),
				account.getEmail(),
				account.getPhoneNumber(),
				account.getRole(),
				account.getMunicipalityId(),
				account.getWardId());
	}
}
