package com.cleancity.pickup.api;

public record StoredCollectionEvidence(
		String objectKey,
		String contentType,
		long sizeBytes,
		String sha256) {
}
