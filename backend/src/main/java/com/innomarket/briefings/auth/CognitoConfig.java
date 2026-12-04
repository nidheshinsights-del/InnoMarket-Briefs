package com.innomarket.briefings.auth;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;

import java.time.Duration;

@Configuration
@EnableConfigurationProperties(CognitoProperties.class)
public class CognitoConfig {

    private static final Duration API_CALL_TIMEOUT =
            Duration.ofSeconds(10);

    private static final Duration API_CALL_ATTEMPT_TIMEOUT =
            Duration.ofSeconds(5);

    @Bean
    public CognitoIdentityProviderClient cognitoIdentityProviderClient(
            CognitoProperties properties
    ) {
        return CognitoIdentityProviderClient.builder()
                .region(Region.of(properties.region()))
                .overrideConfiguration(
                        ClientOverrideConfiguration.builder()
                                .apiCallTimeout(API_CALL_TIMEOUT)
                                .apiCallAttemptTimeout(API_CALL_ATTEMPT_TIMEOUT)
                                .build()
                )
                .build();
    }
}
