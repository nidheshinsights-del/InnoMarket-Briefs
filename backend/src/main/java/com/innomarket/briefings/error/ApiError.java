package com.innomarket.briefings.error;

public record ApiError(
        int status,
        String error,
        String message
) {
}