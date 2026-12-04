package com.innomarket.briefings.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.net.URI;
import java.time.Duration;

@Configuration
@EnableConfigurationProperties(R2Properties.class)
public class R2Config {

    private static final String DEFAULT_R2_REGION =
            "us-east-1";

    private static final Duration API_CALL_TIMEOUT =
            Duration.ofSeconds(10);

    private static final Duration API_CALL_ATTEMPT_TIMEOUT =
            Duration.ofSeconds(5);

    private static ClientOverrideConfiguration overrideConfiguration() {
        return ClientOverrideConfiguration.builder()
                .apiCallTimeout(API_CALL_TIMEOUT)
                .apiCallAttemptTimeout(API_CALL_ATTEMPT_TIMEOUT)
                .build();
    }

    private String r2Endpoint() {
        String value = LocalEnv.get("R2_ENDPOINT");

        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "R2_ENDPOINT environment variable is not set"
            );
        }

        return value;
    }

    private Region r2Region() {
        String value = LocalEnv.get("R2_REGION");

        if (value == null || value.isBlank()) {
            return Region.of(DEFAULT_R2_REGION);
        }

        return Region.of(value);
    }

    private AwsBasicCredentials r2Credentials() {

        String accessKey = LocalEnv.get("R2_ACCESS_KEY_ID");
        String secretKey = LocalEnv.get("R2_SECRET_ACCESS_KEY");

        if (accessKey == null || accessKey.isBlank()) {
            throw new IllegalStateException(
                    "R2_ACCESS_KEY_ID environment variable is not set"
            );
        }

        if (secretKey == null || secretKey.isBlank()) {
            throw new IllegalStateException(
                    "R2_SECRET_ACCESS_KEY environment variable is not set"
            );
        }

        return AwsBasicCredentials.create(accessKey, secretKey);
    }

    @Bean
    public S3Client r2S3Client() {
        return S3Client.builder()
                .endpointOverride(URI.create(r2Endpoint()))
                .region(r2Region())
                .credentialsProvider(
                        StaticCredentialsProvider.create(r2Credentials())
                )
                .overrideConfiguration(overrideConfiguration())
                .build();
    }

    @Bean
    public S3Presigner r2S3Presigner() {
        // The presigner only signs requests locally, so it performs no
        // network calls and exposes no overrideConfiguration to tune.
        return S3Presigner.builder()
                .endpointOverride(URI.create(r2Endpoint()))
                .region(r2Region())
                .credentialsProvider(
                        StaticCredentialsProvider.create(r2Credentials())
                )
                .build();
    }
}
