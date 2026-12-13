package com.example.expatdocuments.config;

import java.net.URI;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;

/** Creates the S3 client used for document storage. */
@Configuration
public class S3Config {
    /**
      * Creates an S3 client configured for the application storage service.
      *
      * @implSpec Implementations must retain the configured endpoint and credentials.
      * @param endpoint endpoint of the S3-compatible storage service
      * @param region AWS region used by the client
      * @param accessKey storage access key
      * @param secretKey storage secret key
      * @return configured S3 client
      */
    @Bean
    S3Client s3Client(
            @Value("${app.storage.endpoint}") final URI endpoint,
            @Value("${app.storage.region}") final String region,
            @Value("${app.storage.access-key}") final String accessKey,
            @Value("${app.storage.secret-key}") final String secretKey) {
        return S3Client.builder()
                .endpointOverride(endpoint)
                .region(Region.of(region))
                .credentialsProvider(
                        StaticCredentialsProvider.create(
                                AwsBasicCredentials.create(accessKey, secretKey)))
                .serviceConfiguration(
                        S3Configuration.builder()
                                .pathStyleAccessEnabled(true)
                                .build())
                .build();
    }
}
