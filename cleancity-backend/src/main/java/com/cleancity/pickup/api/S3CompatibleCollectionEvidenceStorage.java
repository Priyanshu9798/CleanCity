package com.cleancity.pickup.api;

import java.io.IOException;
import java.io.InputStream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;

@Component
public class S3CompatibleCollectionEvidenceStorage implements CollectionEvidenceStorage {

	private final MinioClient minioClient;
	private final String bucket;
	private final boolean createBucket;

	public S3CompatibleCollectionEvidenceStorage(
			MinioClient minioClient,
			@Value("${cleancity.storage.bucket}") String bucket,
			@Value("${cleancity.storage.create-bucket:true}") boolean createBucket) {
		this.minioClient = minioClient;
		this.bucket = bucket;
		this.createBucket = createBucket;
	}

	@Override
	public void store(String objectKey, ValidatedCollectionPhoto photo) {
		try (InputStream input = photo.file().getInputStream()) {
			ensureBucket();
			minioClient.putObject(PutObjectArgs.builder()
					.bucket(bucket)
					.object(objectKey)
					.stream(input, photo.file().getSize(), -1)
					.contentType(photo.contentType())
					.build());
		} catch (IOException exception) {
			throw new EvidenceStorageException("Collection evidence could not be read for storage.", exception);
		} catch (EvidenceStorageException exception) {
			throw exception;
		} catch (Exception exception) {
			throw new EvidenceStorageException("Collection evidence storage is temporarily unavailable.", exception);
		}
	}

	@Override
	public void delete(String objectKey) {
		try {
			minioClient.removeObject(RemoveObjectArgs.builder()
					.bucket(bucket)
					.object(objectKey)
					.build());
		} catch (Exception exception) {
			throw new EvidenceStorageException("Stored collection evidence could not be removed.", exception);
		}
	}

	private void ensureBucket() throws Exception {
		if (!minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
			if (!createBucket) {
				throw new EvidenceStorageException(
						"Configured collection evidence bucket does not exist.",
						new IllegalStateException(bucket));
			}
			minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
		}
	}
}
