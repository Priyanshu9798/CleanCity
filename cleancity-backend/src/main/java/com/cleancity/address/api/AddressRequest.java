package com.cleancity.address.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record AddressRequest(
		@NotBlank @Size(max = 80) String label,
		@NotBlank @Size(max = 500) String address,
		@NotNull @Positive Long wardId) {
}
