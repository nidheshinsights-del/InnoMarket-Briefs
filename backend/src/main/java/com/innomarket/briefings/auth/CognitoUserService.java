package com.innomarket.briefings.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminGetUserRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AttributeType;

@Service
public class CognitoUserService {

    private static final Logger log =
            LoggerFactory.getLogger(CognitoUserService.class);

    private final CognitoIdentityProviderClient cognitoClient;
    private final CognitoProperties properties;

    public CognitoUserService(
            CognitoIdentityProviderClient cognitoClient,
            CognitoProperties properties
    ) {
        this.cognitoClient = cognitoClient;
        this.properties = properties;
    }

    public String getEmail(String username) {
        return getAttribute(username, "email");
    }

    public String getAttribute(String username, String attributeName) {
        try {
            var response = cognitoClient.adminGetUser(
                    AdminGetUserRequest.builder()
                            .userPoolId(properties.userPoolId())
                            .username(username)
                            .build()
            );

            return response.userAttributes()
                    .stream()
                    .filter(attribute ->
                            attributeName.equals(attribute.name()))
                    .map(AttributeType::value)
                    .findFirst()
                    .orElse(null);
        } catch (Exception e) {
            log.warn("Unable to fetch {} for user {} from Cognito: {}", attributeName, username, e.getMessage());
            return null;
        }
    }
}
