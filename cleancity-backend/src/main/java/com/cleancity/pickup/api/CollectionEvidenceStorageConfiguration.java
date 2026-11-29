package com.cleancity.pickup.api;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.minio.MinioClient;

@Configuration
public class CollectionEvidenceStorageConfiguration {

	@Bean
	MinioClient minioClient(
			@Value("${cleancity.storage.endpoint}") String endpoint,
			@Value("${cleancity.storage.region}") String region,
			@Value("${cleancity.storage.access-key}") String accessKey,
			@Value("${cleancity.storage.secret-key}") String secretKey) {
		if (accessKey == null || accessKey.isBlank() || secretKey == null || secretKey.isBlank()) {
			throw new IllegalArgumentException("S3_ACCESS_KEY and S3_SECRET_KEY must be configured.");
		}
		return MinioClient.builder()
				.endpoint(endpoint)
				.credentials(accessKey, secretKey)
				.region(region)
				.build();
	}
}
