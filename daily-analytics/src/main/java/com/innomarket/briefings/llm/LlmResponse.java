package com.innomarket.briefings.llm;

public record LlmResponse(
        String provider,
        String model,
        String originalText
) {
}