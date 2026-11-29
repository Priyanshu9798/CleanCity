package com.cleancity.pickup.api;

import java.time.Instant;

import com.cleancity.pickup.model.PickupCollectionEvidence;

public record CollectionEvidenceResponse(
		String id,
		String type,
		String contentType,
		long sizeBytes,
		Instant createdAt) {

	public static CollectionEvidenceResponse from(PickupCollectionEvidence evidence) {
		return new CollectionEvidenceResponse(
				evidence.getId(),
				evidence.getEvidenceType().name(),
				evidence.getContentType(),
				evidence.getSizeBytes(),
				evidence.getCreatedAt());
	}
}
