package com.innomarket.briefings.model;

public record UserProfile(
        String cognitoSub,
        String email,
        String firstName,
        String lastName,
        String displayName,
        String profilePictureUrl,
        String profilePictureKey,
        String createdAt,
        String updatedAt
) {
    public UserProfile(
            String cognitoSub,
            String email,
            String firstName,
            String lastName,
            String displayName,
            String createdAt,
            String updatedAt
    ) {
        this(cognitoSub, email, firstName, lastName, displayName, null, null, createdAt, updatedAt);
    }
}
