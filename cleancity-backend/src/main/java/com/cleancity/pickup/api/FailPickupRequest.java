package com.cleancity.pickup.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FailPickupRequest(
		@NotBlank @Size(max = 1000) String reason) {
}
