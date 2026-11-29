package com.cleancity.identity.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AcceptAdminInvitationRequest(
		@NotBlank @Size(max = 128) String token,
		@NotBlank @Size(min = 12, max = 128) String password) {
}
