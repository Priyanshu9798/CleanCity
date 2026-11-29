package com.cleancity.pickup.api;

public interface CollectionEvidenceStorage {

	void store(String objectKey, ValidatedCollectionPhoto photo);

	void delete(String objectKey);
}
