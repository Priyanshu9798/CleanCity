package com.cleancity.identity.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import com.cleancity.identity.model.Role;

public record CreateAdminInvitationRequest(
		@NotBlank @Size(min = 2, max = 120) String name,
		@NotBlank @Email @Size(max = 254) String email,
		@NotNull Role role,
		@NotNull @Positive Long municipalityId,
		@Positive Long wardId) {
}
