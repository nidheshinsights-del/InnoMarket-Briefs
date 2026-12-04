package com.innomarket.briefings.config;

import org.springframework.context.annotation.Configuration;

@Configuration
public class RazorpayProperties {

    public String keyId() {
        return required("RAZORPAY_KEY_ID");
    }

    public String keySecret() {
        return required("RAZORPAY_KEY_SECRET");
    }

    public String webhookSecret() {
        return required("RAZORPAY_WEBHOOK_SECRET");
    }

    public int orderAmountPaise() {
        String value = LocalEnv.get("RAZORPAY_ORDER_AMOUNT_PAISE");

        if (value == null || value.isBlank()) {
            return 9900;
        }

        try {
            int amount = Integer.parseInt(value);

            if (amount <= 0) {
                throw new IllegalStateException(
                    "RAZORPAY_ORDER_AMOUNT_PAISE must be greater than zero"
                );
            }

            return amount;
        } catch (NumberFormatException exception) {
            throw new IllegalStateException(
                "RAZORPAY_ORDER_AMOUNT_PAISE must be a valid integer",
                exception
            );
        }
    }

    private String required(String name) {
        String value = LocalEnv.get(name);

        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                "Missing environment variable: " + name
            );
        }

        return value;
    }
}