package com.cleancity.worker.api;

import jakarta.validation.constraints.Size;

public record ReviewWorkerApplicationRequest(
		@Size(max = 1000) String reason) {
}
