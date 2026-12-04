package com.cleancity.pickup.api;

import java.io.IOException;
import java.io.InputStream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

@Component
public class S3CompatibleCollectionEvidenceStorage implements CollectionEvidenceStorage {

	private final S3Client s3Client;
	private final String bucket;
	private final boolean createBucket;

	public S3CompatibleCollectionEvidenceStorage(
			S3Client s3Client,
			@Value("${cleancity.storage.bucket}") String bucket,
			@Value("${cleancity.storage.create-bucket:true}") boolean createBucket) {
		this.s3Client = s3Client;
		this.bucket = bucket;
		this.createBucket = createBucket;
	}

	@Override
	public void store(String objectKey, ValidatedCollectionPhoto photo) {
		try (InputStream input = photo.file().getInputStream()) {
			ensureBucket();
			s3Client.putObject(PutObjectRequest.builder()
					.bucket(bucket)
					.key(objectKey)
					.contentType(photo.contentType())
					.build(), RequestBody.fromInputStream(input, photo.file().getSize()));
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
			s3Client.deleteObject(DeleteObjectRequest.builder()
					.bucket(bucket)
					.key(objectKey)
					.build());
		} catch (Exception exception) {
			throw new EvidenceStorageException("Stored collection evidence could not be removed.", exception);
		}
	}

	private void ensureBucket() {
		try {
			s3Client.headBucket(HeadBucketRequest.builder().bucket(bucket).build());
		} catch (S3Exception exception) {
			if (exception.statusCode() != 404) {
				throw exception;
			}
			if (!createBucket) {
				throw new EvidenceStorageException(
						"Configured collection evidence bucket does not exist.",
						new IllegalStateException(bucket));
			}
			s3Client.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
		}
	}
}
