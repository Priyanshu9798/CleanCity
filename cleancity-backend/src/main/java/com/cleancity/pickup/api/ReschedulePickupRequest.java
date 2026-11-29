package com.cleancity.pickup.api;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReschedulePickupRequest(
		@NotNull LocalDate date,
		@NotBlank @Size(max = 24) String slotId) {
}
