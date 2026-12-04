package com.innomarket.briefings.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "r2")
public record R2Properties(
        String bucketName,
        long presignedUrlDurationMinutes
) {
}
