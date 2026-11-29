package com.cleancity.pickup.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.cleancity.pickup.model.PickupCollection;
import com.cleancity.pickup.model.PickupCollectionEvidence;

public record CollectionCompletionResponse(
		String pickupId,
		String status,
		BigDecimal weightKg,
		String segregationStatus,
		Instant collectedAt,
		List<CollectionEvidenceResponse> evidence) {

	public static CollectionCompletionResponse from(
			PickupCollection collection,
			List<PickupCollectionEvidence> evidence) {
		return new CollectionCompletionResponse(
				collection.getPickupRequestId(),
				"COLLECTED",
				collection.getWeightKg(),
				collection.getSegregationStatus().name(),
				collection.getCollectedAt(),
				evidence.stream().map(CollectionEvidenceResponse::from).toList());
	}
}
