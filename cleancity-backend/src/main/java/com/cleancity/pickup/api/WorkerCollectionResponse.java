package com.cleancity.pickup.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record WorkerCollectionResponse(
		String pickupId,
		LocalDate collectionDate,
		String category,
		BigDecimal weightKg,
		String segregationStatus,
		Instant collectedAt) {

	public static WorkerCollectionResponse from(WorkerCollectionProjection collection) {
		return new WorkerCollectionResponse(
				collection.getPickupId(),
				collection.getCollectionDate(),
				collection.getCategory(),
				collection.getWeightKg(),
				collection.getSegregationStatus().name(),
				collection.getCollectedAt());
	}
}
