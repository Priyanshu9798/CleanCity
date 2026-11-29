package com.cleancity.pickup.api;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import com.cleancity.pickup.model.CollectionSegregation;

public record CompleteCollectionRequest(
		@NotBlank @Pattern(regexp = "\\d{6}") String code,
		@NotNull @DecimalMin("0.01") @Digits(integer = 6, fraction = 2) BigDecimal weightKg,
		@NotNull CollectionSegregation segregationStatus) {
}
