package com.innomarket.briefings.model;

public record CheckoutResponse(
        String keyId,
        String orderId,
        long amount,
        String currency,
        String category
) {
}