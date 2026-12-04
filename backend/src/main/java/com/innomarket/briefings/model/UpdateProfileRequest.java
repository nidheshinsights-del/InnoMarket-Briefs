package com.innomarket.briefings.model;

public record UpdateProfileRequest(
        String firstName,
        String lastName,
        String displayName
) {
}
