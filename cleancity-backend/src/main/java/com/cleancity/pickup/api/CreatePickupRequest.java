package com.cleancity.pickup.api;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreatePickupRequest(
		@NotBlank @Size(max = 36) String addressId,
		@NotBlank @Size(max = 60) String category,
		@NotNull LocalDate date,
		@NotBlank @Size(max = 24) String slotId,
		@Size(max = 1000) String notes) {
}
