package com.innomarket.briefings.model;

public record ConfirmPaymentRequest(
        String razorpayOrderId,
        String razorpayPaymentId,
        String razorpaySignature
) {
}
