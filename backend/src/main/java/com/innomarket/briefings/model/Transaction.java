package com.innomarket.briefings.model;

public record Transaction(
        String transactionId,
        String category,
        long amount,
        String currency,
        String paymentMethod,
        String status,
        String razorpayPaymentId,
        String createdAt
) {
}