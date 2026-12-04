package com.innomarket.briefings.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClientBuilder;

import java.net.URI;
import java.time.Duration;

@Configuration
public class DynamoDbConfig {

    private static final String DEFAULT_REGION = "us-east-1";

    private static final Duration API_CALL_TIMEOUT =
            Duration.ofSeconds(10);

    private static final Duration API_CALL_ATTEMPT_TIMEOUT =
            Duration.ofSeconds(5);

    @Bean
    public DynamoDbClient dynamoDbClient() {
        DynamoDbClientBuilder builder = DynamoDbClient.builder()
                .region(Region.of(region()))
                .overrideConfiguration(
                        ClientOverrideConfiguration.builder()
                                .apiCallTimeout(API_CALL_TIMEOUT)
                                .apiCallAttemptTimeout(API_CALL_ATTEMPT_TIMEOUT)
                                .build()
                );

        String endpoint = LocalEnv.get("DYNAMODB_ENDPOINT");
        if (endpoint != null && !endpoint.isBlank()) {
            builder.endpointOverride(URI.create(endpoint));
        }

        return builder.build();
    }

    private String region() {
        String value = LocalEnv.get("AWS_REGION");

        if (value == null || value.isBlank()) {
            return DEFAULT_REGION;
        }

        return value;
    }
}