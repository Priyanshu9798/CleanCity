package com.cleancity.pickup.api;

import org.springframework.web.multipart.MultipartFile;

import com.cleancity.pickup.model.CollectionEvidenceType;

public record ValidatedCollectionPhoto(
		MultipartFile file,
		CollectionEvidenceType type,
		String contentType,
		String sha256) {
}
