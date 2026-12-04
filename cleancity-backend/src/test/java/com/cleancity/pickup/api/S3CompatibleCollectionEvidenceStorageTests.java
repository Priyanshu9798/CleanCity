package com.cleancity.pickup.api;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import com.cleancity.pickup.model.CollectionEvidenceType;

import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

class S3CompatibleCollectionEvidenceStorageTests {

	private final S3Client s3Client = mock();

	@Test
	void productionStorageFailsClearlyInsteadOfCreatingAnUnprovisionedBucket() throws Exception {
		when(s3Client.headBucket(any(HeadBucketRequest.class)))
				.thenThrow(S3Exception.builder().statusCode(404).build());
		S3CompatibleCollectionEvidenceStorage storage =
				new S3CompatibleCollectionEvidenceStorage(s3Client, "private-evidence", false);
		ValidatedCollectionPhoto photo = photo();

		assertThrows(EvidenceStorageException.class, () -> storage.store("evidence/one.jpg", photo));

		verify(s3Client, never()).createBucket(any(CreateBucketRequest.class));
		verify(s3Client, never()).putObject(any(PutObjectRequest.class), any(RequestBody.class));
	}

	@Test
	void developmentStorageCreatesMissingLocalBucket() throws Exception {
		when(s3Client.headBucket(any(HeadBucketRequest.class)))
				.thenThrow(S3Exception.builder().statusCode(404).build());
		S3CompatibleCollectionEvidenceStorage storage =
				new S3CompatibleCollectionEvidenceStorage(s3Client, "local-evidence", true);

		storage.store("evidence/one.jpg", photo());

		verify(s3Client).createBucket(any(CreateBucketRequest.class));
		verify(s3Client).putObject(any(PutObjectRequest.class), any(RequestBody.class));
	}

	private ValidatedCollectionPhoto photo() {
		return new ValidatedCollectionPhoto(
				new MockMultipartFile("before", "one.jpg", "image/jpeg", new byte[] {1, 2, 3}),
				CollectionEvidenceType.BEFORE,
				"image/jpeg",
				"0".repeat(64));
	}
}
