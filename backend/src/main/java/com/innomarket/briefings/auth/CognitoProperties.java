package com.innomarket.briefings.auth;

import com.innomarket.briefings.config.LocalEnv;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "cognito")
public record CognitoProperties(
        String userPoolId,
        String clientId
) {

    private static final String DEFAULT_REGION = "us-east-1";

    public String region() {
        String region = LocalEnv.get("COGNITO_REGION");

        if (region == null || region.isBlank()) {
            return DEFAULT_REGION;
        }

        return region;
    }
}