package com.cleancity.pickup.api;

import java.net.URI;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;

@Configuration
public class CollectionEvidenceStorageConfiguration {

	@Bean
	S3Client s3Client(
			@Value("${cleancity.storage.endpoint}") String endpoint,
			@Value("${cleancity.storage.region}") String region,
			@Value("${cleancity.storage.access-key}") String accessKey,
			@Value("${cleancity.storage.secret-key}") String secretKey) {
		if (accessKey == null || accessKey.isBlank() || secretKey == null || secretKey.isBlank()) {
			throw new IllegalArgumentException("S3_ACCESS_KEY and S3_SECRET_KEY must be configured.");
		}
		return S3Client.builder()
				.endpointOverride(URI.create(endpoint))
				.credentialsProvider(StaticCredentialsProvider.create(
						AwsBasicCredentials.create(accessKey, secretKey)))
				.region(Region.of(region))
				.serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
				.build();
	}
}
