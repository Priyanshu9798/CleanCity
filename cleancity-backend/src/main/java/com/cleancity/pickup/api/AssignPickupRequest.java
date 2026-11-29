package com.cleancity.pickup.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AssignPickupRequest(
		@NotBlank @Size(max = 36) String workerId) {
}
