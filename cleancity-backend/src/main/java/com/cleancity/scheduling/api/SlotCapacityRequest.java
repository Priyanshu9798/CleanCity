package com.cleancity.scheduling.api;

import java.time.LocalDate;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record SlotCapacityRequest(
		@NotNull @Positive Long wardId,
		@NotNull LocalDate date,
		@NotBlank @Size(max = 24) String slotId,
		@NotNull @Min(0) @Max(10000) Integer capacity) {
}
