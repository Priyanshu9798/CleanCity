package com.cleancity.complaint.api;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateComplaintRequest(
	@NotBlank @Size(max=60) String category,
	@NotBlank @Size(max=500) String location,
	@NotBlank @Size(max=2000) String description,
	@NotBlank @Size(max=16) String severity,
	@DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
	@DecimalMin("-180") @DecimalMax("180") BigDecimal longitude) {}
