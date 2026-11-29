package com.cleancity.worker.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SubmitWorkerApplicationRequest(
		@NotBlank @Size(max = 1000) String reference) {
}
