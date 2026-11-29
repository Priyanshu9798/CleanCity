package com.cleancity.pickup.api;

import java.util.List;

public record PickupPageResponse(
		List<PickupResponse> items,
		int page,
		int size,
		long totalElements,
		int totalPages) {
}
