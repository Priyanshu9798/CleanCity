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

import io.minio.BucketExistsArgs;
import io.minio.MinioClient;
import io.minio.MakeBucketArgs;
import io.minio.PutObjectArgs;

class S3CompatibleCollectionEvidenceStorageTests {

	private final MinioClient minioClient = mock();

	@Test
	void productionStorageFailsClearlyInsteadOfCreatingAnUnprovisionedBucket() throws Exception {
		when(minioClient.bucketExists(any(BucketExistsArgs.class))).thenReturn(false);
		S3CompatibleCollectionEvidenceStorage storage =
				new S3CompatibleCollectionEvidenceStorage(minioClient, "private-evidence", false);
		ValidatedCollectionPhoto photo = photo();

		assertThrows(EvidenceStorageException.class, () -> storage.store("evidence/one.jpg", photo));

		verify(minioClient, never()).makeBucket(any(MakeBucketArgs.class));
		verify(minioClient, never()).putObject(any(PutObjectArgs.class));
	}

	@Test
	void developmentStorageCreatesMissingLocalBucket() throws Exception {
		when(minioClient.bucketExists(any(BucketExistsArgs.class))).thenReturn(false);
		S3CompatibleCollectionEvidenceStorage storage =
				new S3CompatibleCollectionEvidenceStorage(minioClient, "local-evidence", true);

		storage.store("evidence/one.jpg", photo());

		verify(minioClient).makeBucket(any(MakeBucketArgs.class));
		verify(minioClient).putObject(any(PutObjectArgs.class));
	}

	private ValidatedCollectionPhoto photo() {
		return new ValidatedCollectionPhoto(
				new MockMultipartFile("before", "one.jpg", "image/jpeg", new byte[] {1, 2, 3}),
				CollectionEvidenceType.BEFORE,
				"image/jpeg",
				"0".repeat(64));
	}
}
