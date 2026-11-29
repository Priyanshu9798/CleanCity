package com.cleancity.identity.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
		@NotBlank @Size(min = 2, max = 120) String name,
		@Pattern(regexp = "(?:[0-9]{10})?") String phone) {
}
